package com.restaurantpro.network

import android.content.Context
import android.net.wifi.WifiManager
import android.os.PowerManager

/** CPU + Wi-Fi only. Never keeps the display on. Held solely while serving. */
class ServerPowerLocks(context: Context) {
    private val cpu = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RestaurantPro:LocalServer").apply { setReferenceCounted(false) }
    @Suppress("DEPRECATION")
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
        .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "RestaurantPro:LocalServerWifi").apply { setReferenceCounted(false) }
    val held: Boolean get() = cpu.isHeld && wifi.isHeld
    @Suppress("WakelockTimeout")
    fun acquire() {
        try { cpu.acquire(); wifi.acquire() }
        catch (e: Exception) { release(); throw e }
    }
    fun release() {
        if (wifi.isHeld) wifi.release()
        if (cpu.isHeld) cpu.release()
    }
}
