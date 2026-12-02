package com.restaurantpro.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Actor(val id: Long, val name: String, val role: String) {
    fun requireAdmin() { require(role == "admin") { "Se necesita autorización de administración." } }
}
object Passwords {
    private const val ITERATIONS = 200000
    fun hash(password: String): String {
        require(password.length >= 4) { "La clave necesita al menos 4 caracteres." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "$ITERATIONS:${Base64.getEncoder().encodeToString(salt)}:${Base64.getEncoder().encodeToString(derive(password, salt, ITERATIONS))}"
    }
    fun verify(password: String, encoded: String): Boolean = runCatching {
        val pieces = encoded.split(':')
        require(pieces.size == 3)
        val iterations = pieces[0].toInt()
        require(iterations in 100000..1000000)
        val salt = Base64.getDecoder().decode(pieces[1])
        val expected = Base64.getDecoder().decode(pieces[2])
        require(salt.size == 16 && expected.size == 32)
        MessageDigest.isEqual(derive(password, salt, iterations), expected)
    }.getOrDefault(false)
    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val key = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).encoded } finally { key.clearPassword() }
    }
    fun normalize(name: String): String = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
        .replace("\\p{M}".toRegex(), "").lowercase(java.util.Locale.ROOT).replace("\\s+".toRegex(), " ")
    fun digest(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}

/** Rate limiter uses monotonic time; PINs and tokens never go in an audit detail. */
class LoginLimiter(private val clock: () -> Long = { android.os.SystemClock.elapsedRealtime() }) {
    private val failures = mutableMapOf<String, Pair<Int, Long>>()
    @Synchronized fun check(key: String) {
        val until = failures[key]?.second ?: 0
        require(clock() >= until) { "Demasiados intentos. Espera un minuto." }
    }
    @Synchronized fun failed(key: String) {
        if (failures.size > 2048) failures.clear()
        val count = (failures[key]?.first ?: 0) + 1
        failures[key] = if (count >= 5) 0 to clock() + 60000 else count to 0
    }
    @Synchronized fun success(key: String) { failures.remove(key) }
}
