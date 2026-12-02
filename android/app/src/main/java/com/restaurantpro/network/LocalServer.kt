package com.restaurantpro.network

import com.restaurantpro.core.WireLine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/** Bounded workers, bounded UTF-8 frames, one request/connection, explicit stop. */
class LocalServer(private val handler: ProtocolHandler) {
    data class Status(val running: Boolean = false, val port: Int = 0, val message: String = "Servidor detenido")
    private val mutableStatus = MutableStateFlow(Status())
    val status = mutableStatus.asStateFlow()
    private var listener: ServerSocket? = null
    private var scope: CoroutineScope? = null
    private val clients = ConcurrentHashMap.newKeySet<Socket>()
    @Synchronized fun start(preferred: Int) {
        if (listener != null) return
        require(preferred in 1024..65535)
        val ports = (listOf(preferred) + (5510..5515)).distinct()
        var bound: ServerSocket? = null
        for (port in ports) {
            try { bound = ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress("0.0.0.0", port), 8) }; break }
            catch (_: java.io.IOException) { bound?.close(); bound = null }
        }
        if (bound == null) { mutableStatus.value = Status(message = "No se pudo abrir el puerto. Revisa la configuración."); return }
        listener = bound
        val server = bound
        val ownScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = ownScope
        mutableStatus.value = Status(true, server.localPort, if (server.localPort == preferred) "Servidor activo" else "Puerto $preferred ocupado; usa ${server.localPort}")
        val slots = Semaphore(8)
        ownScope.launch {
            try {
                while (isActive) {
                    val client = server.accept()
                    if (!slots.tryAcquire()) { client.close(); continue }
                    clients.add(client)
                    launch {
                        try {
                            client.use {
                                it.soTimeout = 10000
                                val response = try {
                                    val request = JSONObject(WireLine.utf8(WireLine.read(it.getInputStream().buffered())))
                                    handler.handle(request, it.inetAddress.hostAddress ?: "desconocido")
                                } catch (_: Exception) { JSONObject().put("ok", false).put("message", "Petición inválida o incompleta (máximo 64 KiB, JSON UTF-8 terminado en salto de línea).") }
                                val bytes = (response.toString() + "\n").toByteArray(Charsets.UTF_8)
                                require(bytes.size <= WireLine.LIMIT)
                                it.getOutputStream().write(bytes); it.getOutputStream().flush()
                            }
                        } catch (_: java.io.IOException) { /* connection dropped: no success sent; durable receipt permits safe retry */ }
                        finally { clients.remove(client); slots.release() }
                    }
                }
            } catch (e: java.io.IOException) {
                if (isActive) mutableStatus.value = Status(message = "Servidor interrumpido. Actívalo de nuevo desde Red.")
            }
        }
    }
    @Synchronized fun stop() {
        listener?.close(); listener = null
        clients.forEach { runCatching { it.close() } }; clients.clear()
        scope?.cancel(); scope = null
        handler.revokeSessions()
        mutableStatus.value = Status()
    }
}
