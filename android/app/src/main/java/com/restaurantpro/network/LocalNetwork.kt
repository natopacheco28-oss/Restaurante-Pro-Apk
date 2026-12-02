package com.restaurantpro.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.restaurantpro.core.LanIpv4
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

fun interface LanConnector { fun connect(host: String, port: Int): Socket }

data class LanAddress(val ip: String, val prefix: Int, val label: String, val interfaceName: String, val network: Network?)

/** Use actual LAN LinkProperties, not allNetworks indiscriminately or mobile data. */
class LocalNetwork(private val context: Context) : LanConnector {
    fun addresses(): List<LanAddress> {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val managed = cm.allNetworks.flatMap { network ->
            val capabilities = cm.getNetworkCapabilities(network)
            val lan = capabilities != null && !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
                !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            val properties = cm.getLinkProperties(network)
            if (!lan || properties == null) emptyList() else properties.linkAddresses.mapNotNull { link ->
                val ip = link.address as? Inet4Address
                if (ip == null || !LanIpv4.usable(LanIpv4.parse(ip.hostAddress!!))) null
                else LanAddress(ip.hostAddress!!, link.prefixLength,
                    if (capabilities!!.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) "Wi-Fi" else "Ethernet",
                    properties.interfaceName.orEmpty(), network)
            }
        }
        // Some hotspot/OEM interfaces are not exposed as ConnectivityManager networks.
        val known = managed.map { it.ip }.toSet()
        val fallback = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().filter { iface ->
                iface.isUp && !iface.isLoopback && Regex("^(wlan|wifi|ap|swlan|eth|en|rndis|usb).*", RegexOption.IGNORE_CASE).matches(iface.name)
            }.flatMap { iface -> iface.interfaceAddresses.mapNotNull { link ->
                val ip = link.address as? Inet4Address
                if (ip == null || ip.hostAddress in known || !LanIpv4.usable(LanIpv4.parse(ip.hostAddress!!))) null
                else LanAddress(ip.hostAddress!!, link.networkPrefixLength.toInt(), "LAN / punto de acceso", iface.name, null)
            } }
        }.getOrDefault(emptyList())
        return (managed + fallback).distinctBy { it.ip to it.interfaceName }
    }
    override fun connect(host: String, port: Int): Socket {
        require(port in 1024..65535) { "El puerto de la principal debe estar entre 1024 y 65535." }
        val links = addresses()
        val selected = links[LanIpv4.select(host, links.map { LanIpv4.Link(it.ip, it.prefix) })]
        val normalized = LanIpv4.normalized(host)
        val bytes = normalized.split('.').map { it.toInt().toByte() }.toByteArray()
        val socket = selected.network?.socketFactory?.createSocket() ?: Socket()
        try {
            // Hotspot fallback: explicitly bind the LAN source instead of using cellular.
            if (selected.network == null) socket.bind(InetSocketAddress(selected.ip, 0))
            socket.connect(InetSocketAddress(InetAddress.getByAddress(bytes), port), 5000)
            socket.soTimeout = 10000
            return socket
        } catch (e: IOException) {
            socket.close()
            throw IOException("No se pudo conectar a $normalized:$port por ${selected.label}. Revisa que la principal muestre SERVIDOR ACTIVO, el puerto y que el router no aísle a los equipos (red de invitados/AP isolation).", e)
        }
    }
}

fun localIps(context: Context): List<String> = LocalNetwork(context).addresses().map { it.ip }.distinct()
