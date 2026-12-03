package com.restaurantpro.core

/** Literal IPv4 only: never DNS, cellular/public-IP inference or Internet probes. */
object LanIpv4 {
    data class Link(val address: String, val prefixLength: Int)
    fun parse(text: String): Long {
        val parts = text.trim().split('.')
        require(parts.size == 4 && parts.all { it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255 }) {
            "Escribe solo la IPv4 de la principal, por ejemplo 192.168.1.25, sin http:// ni puerto."
        }
        return parts.fold(0L) { value, part -> (value shl 8) or part.toLong() }
    }
    fun normalized(text: String): String {
        val value = parse(text)
        return (3 downTo 0).joinToString(".") { ((value shr (it * 8)) and 255).toString() }
    }
    fun usable(value: Long): Boolean = value ushr 24 !in setOf(0L, 127L) && value ushr 24 < 224
    fun sameSubnet(left: Long, right: Long, prefix: Int): Boolean {
        require(prefix in 1..32)
        return left shr (32 - prefix) == right shr (32 - prefix)
    }
    private fun intranet(value: Long): Boolean = value ushr 24 == 10L || value ushr 20 == 0xAC1L ||
        value ushr 16 == 0xC0A8L || value ushr 22 == 0x191L || value ushr 16 == 0xA9FEL

    /** Return the Wi-Fi/Ethernet link index, allowing CGNAT and public on-link LANs. */
    fun select(host: String, links: List<Link>): Int {
        val target = parse(host)
        require(usable(target)) { "Esa IP no identifica una principal en la red. No uses 0.0.0.0, localhost, multicast ni broadcast." }
        require(links.isNotEmpty()) { "Conecta este equipo al Wi-Fi del establecimiento o a Ethernet. No necesita Internet." }
        val direct = links.indices.filter { index ->
            val link = links[index]
            link.prefixLength in 1..32 && sameSubnet(target, parse(link.address), link.prefixLength)
        }.maxByOrNull { links[it].prefixLength }
        if (direct != null) {
            val prefix = links[direct].prefixLength
            if (prefix <= 30) {
                val hostMask = (1L shl (32 - prefix)) - 1
                require(target and hostMask != 0L && target and hostMask != hostMask) {
                    "Escribe la IP del equipo principal, no la dirección de subred o broadcast."
                }
            }
            return direct
        }
        // Routed private LANs/VLANs are allowed, but sockets still use Wi-Fi/Ethernet.
        require(intranet(target)) {
            "La IP no pertenece a la red Wi-Fi/Ethernet detectada. Usa Buscar principal por Wi-Fi o copia la IP mostrada en Red local de la principal."
        }
        return 0
    }
}
