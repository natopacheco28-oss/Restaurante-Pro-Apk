package com.restaurantpro.network

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.restaurantpro.core.WireLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.devicePreferences by preferencesDataStore("device")
data class DeviceConfig(val mode: String = "principal", val dark: Boolean = false, val host: String = "", val port: Int = 5510,
                        val token: String = "", val user: String = "", val pending: String = "") {
    // These values were already persisted only after a successful remote login.
    // Deriving readiness also recognizes tablets configured by v1.0.2, without a reset.
    val hasRemoteConnection: Boolean get() = host.isNotBlank() && port in 1024..65535 && user.isNotBlank()
}
class DeviceStore(private val context: Context) {
    val flow = context.devicePreferences.data
    suspend fun read(): DeviceConfig {
        val p = flow.first()
        return DeviceConfig(p[stringPreferencesKey("mode")] ?: "principal", p[booleanPreferencesKey("dark")] ?: false,
            p[stringPreferencesKey("host")] ?: "", p[intPreferencesKey("port")] ?: 5510,
            p[stringPreferencesKey("token")] ?: "", p[stringPreferencesKey("user")] ?: "", p[stringPreferencesKey("pending")] ?: "")
    }
    suspend fun save(value: DeviceConfig) { context.devicePreferences.edit { p ->
        p[stringPreferencesKey("mode")] = value.mode; p[booleanPreferencesKey("dark")] = value.dark
        p[stringPreferencesKey("host")] = value.host; p[intPreferencesKey("port")] = value.port
        p[stringPreferencesKey("token")] = value.token; p[stringPreferencesKey("user")] = value.user
        p[stringPreferencesKey("pending")] = value.pending
    } }
}
class RemoteClient(private val store: DeviceStore, private val connector: LanConnector) {
    var sessionToken: String = ""
        private set
    var userId: Long = 0
        private set
    suspend fun login(config: DeviceConfig, password: String, persistConnection: Boolean = true) {
        logout()
        require(config.mode in setOf("mesero", "cocina") && config.port in 1024..65535)
        val reply = request(config, JSONObject().put("action", "login").put("role", config.mode).put("user", config.user).put("pin", password), false)
        sessionToken = reply.optString("session_token")
        require(sessionToken.isNotBlank()) { "La principal no entregó una sesión. Registra un usuario activo con este rol en Personal de la principal Android. El modo libre de las APK antiguas no permite entrar con este cliente." }
        userId = reply.getJSONObject("user").getLong("id")
        if (persistConnection) store.save(config)
    }
    fun logout() { sessionToken = ""; userId = 0 }
    suspend fun request(config: DeviceConfig, payload: JSONObject, authenticated: Boolean = true): JSONObject = withContext(Dispatchers.IO) {
        val request = JSONObject(payload.toString()).put("token", config.token)
        if (authenticated) request.put("session_token", sessionToken).put("user_id", userId).put("role", config.mode)
        val bytes = (request.toString() + "\n").toByteArray()
        require(bytes.size <= WireLine.LIMIT)
        connector.connect(config.host.trim(), config.port).use { socket ->
            socket.getOutputStream().write(bytes); socket.getOutputStream().flush()
            // Password verification on lower-end tablets can exceed the normal 10s read budget.
            // Keep the legacy framing/timeout unchanged for every other action.
            if (payload.optString("action") == "login") socket.soTimeout = 30000
            val reply = try { JSONObject(WireLine.utf8(WireLine.read(socket.getInputStream().buffered()))) }
            catch (e: java.net.SocketTimeoutException) {
                val message = if (payload.optString("action") == "login")
                    "La principal ${config.host}:${config.port} aceptó la conexión pero no completó el acceso en 30 segundos. Comprueba el servidor activo, las restricciones de batería y la red Wi-Fi. Tu PIN permanece para reintentar."
                else "La principal no respondió a tiempo. Si enviaste un pedido, conserva el pendiente y reintenta con el mismo identificador; no lo envíes como uno nuevo."
                throw java.io.IOException(message, e)
            }
            if (reply.optBoolean("session_revoked")) logout()
            check(reply.optBoolean("ok")) { reply.optString("message", "El servidor rechazó la operación.") }
            reply
        }
    }
    suspend fun sendOrder(config: DeviceConfig, payload: JSONObject): JSONObject {
        val pending = JSONObject().put("host", config.host).put("port", config.port).put("user_id", userId).put("request", payload)
        val existing = store.read().pending
        require(existing.isBlank() || existing == pending.toString()) { "Hay un pedido pendiente: concílialo o reinténtalo antes de enviar otro." }
        store.save(config.copy(pending = pending.toString())) // before network; no session/PIN persisted
        val response = request(config, payload)
        store.save(config.copy(pending = "")) // ONLY after positive ACK
        return response
    }
    suspend fun retryPending(config: DeviceConfig): JSONObject {
        val pending = JSONObject(store.read().pending)
        require(pending.getString("host") == config.host && pending.getInt("port") == config.port && pending.getLong("user_id") == userId) { "El pendiente pertenece a otra conexión o usuario." }
        return sendOrder(config, pending.getJSONObject("request"))
    }
}
