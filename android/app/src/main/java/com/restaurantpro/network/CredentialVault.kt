package com.restaurantpro.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Opt-in, device-local credentials. Never included in restaurant backups or DataStore. */
class CredentialVault(context: Context) {
    data class Login(val user: String, val password: String)
    private val preferences = context.getSharedPreferences("remembered-logins", Context.MODE_PRIVATE)
    private val alias = "restaurantpro.remembered-logins.v1"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun slot(mode: String, host: String, port: Int): String {
        require(mode in setOf("principal", "mesero", "cocina"))
        return if (mode == "principal") mode else "$mode:${host.trim()}:$port"
    }
    @Synchronized fun read(mode: String, host: String = "", port: Int = 5510): Login? {
        val slot = slot(mode, host, port)
        val encoded = preferences.getString(slot, null) ?: return null
        val parts = encoded.split(':')
        require(parts.size == 2) { "Credenciales guardadas inválidas. Desmarca Recordar y vuelve a ingresar." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        cipher.updateAAD(slot.toByteArray(Charsets.UTF_8))
        val json = JSONObject(String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8))
        return Login(json.getString("user"), json.getString("password"))
    }
    @Synchronized fun save(mode: String, host: String = "", port: Int = 5510, login: Login) {
        val slot = slot(mode, host, port)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(slot.toByteArray(Charsets.UTF_8))
        val bytes = JSONObject().put("user", login.user).put("password", login.password).toString().toByteArray(Charsets.UTF_8)
        val encoded = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(cipher.doFinal(bytes), Base64.NO_WRAP)
        check(preferences.edit().putString(slot, encoded).commit()) { "No se pudo recordar el acceso." }
    }
    @Synchronized fun forget(mode: String, host: String = "", port: Int = 5510) {
        check(preferences.edit().remove(slot(mode, host, port)).commit()) { "No se pudo olvidar el acceso guardado." }
    }
}
