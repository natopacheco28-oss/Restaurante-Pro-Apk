package com.restaurantpro.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.restaurantpro.core.LanIpv4
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.net.Inet4Address
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/** DNS-SD is only an address hint, never authentication or confirmation of an order. */
class WifiDiscovery(context: Context) {
    data class Principal(val name: String, val host: String, val port: Int)
    private val manager = context.getSystemService(NsdManager::class.java)
    private val localNetwork = LocalNetwork(context)
    companion object { const val TYPE = "_restaurantpro._tcp." }

    suspend fun search(durationMillis: Long = 10000): List<Principal> = coroutineScope {
        require(localNetwork.addresses().isNotEmpty()) { "Conecta este equipo al Wi-Fi del establecimiento para buscar la principal." }
        val found = ConcurrentHashMap<String, Principal>()
        val queue = Channel<NsdServiceInfo>(32)
        val error = CompletableDeferred<String>()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onStartDiscoveryFailed(type: String, code: Int) { error.complete("Android no pudo iniciar la búsqueda ($code). Puedes escribir la IP manualmente.") }
            override fun onStopDiscoveryFailed(type: String, code: Int) = Unit
            override fun onServiceFound(info: NsdServiceInfo) { queue.trySend(info) }
            override fun onServiceLost(info: NsdServiceInfo) { found.entries.removeAll { it.value.name == info.serviceName } }
        }
        val resolver = launch {
            for (info in queue) {
                val resolved = resolve(info) ?: continue
                val ips = if (Build.VERSION.SDK_INT >= 34) resolved.hostAddresses else listOfNotNull(resolved.host)
                ips.filterIsInstance<Inet4Address>().forEach { address ->
                    val host = address.hostAddress ?: return@forEach
                    if (resolved.port in 1024..65535 && runCatching {
                        LanIpv4.select(host, localNetwork.addresses().map { LanIpv4.Link(it.ip, it.prefix) })
                    }.isSuccess) {
                        found["$host:${resolved.port}"] = Principal(resolved.serviceName, host, resolved.port)
                    }
                }
            }
        }
        try {
            manager.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            val failure = withTimeoutOrNull(durationMillis) { error.await() }
            check(failure == null) { failure.orEmpty() }
            found.values.sortedWith(compareBy<Principal> { it.name }.thenBy { it.host })
        } finally {
            runCatching { manager.stopServiceDiscovery(listener) }
            queue.close(); resolver.cancelAndJoin()
        }
    }
    @Suppress("DEPRECATION")
    private suspend fun resolve(info: NsdServiceInfo): NsdServiceInfo? = suspendCancellableCoroutine { continuation ->
        try {
            manager.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(service: NsdServiceInfo, code: Int) { if (continuation.isActive) continuation.resume(null) }
                override fun onServiceResolved(service: NsdServiceInfo) { if (continuation.isActive) continuation.resume(service) }
            })
        } catch (_: Exception) { if (continuation.isActive) continuation.resume(null) }
    }
}

internal fun principalAnnouncement(name: String, listeningPort: Int): NsdServiceInfo {
    require(listeningPort in 1024..65535)
    return NsdServiceInfo().apply {
        serviceName = "Restaurant Pro - ${name.take(15)}"
        serviceType = WifiDiscovery.TYPE
        port = listeningPort
        setAttribute("protocol", "2")
    }
}

class PrincipalAdvertisement(context: Context) {
    private val manager = context.getSystemService(NsdManager::class.java)
    private var registration: NsdManager.RegistrationListener? = null
    @Synchronized fun start(name: String, listeningPort: Int) {
        stop()
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(info: NsdServiceInfo, code: Int) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, code: Int) = Unit
        }
        registration = listener
        val info = principalAnnouncement(name, listeningPort)
        // NSD may be blocked by an OEM/router. Manual TCP must remain available.
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }
    @Synchronized fun stop() {
        registration?.let { runCatching { manager.unregisterService(it) } }
        registration = null
    }
}
