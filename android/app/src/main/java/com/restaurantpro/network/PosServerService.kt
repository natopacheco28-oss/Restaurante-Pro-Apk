package com.restaurantpro.network

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.os.Build
import android.os.IBinder
import com.restaurantpro.MainActivity
import com.restaurantpro.RestaurantApp
import kotlinx.coroutines.*
import java.net.Inet4Address

class PosServerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("local-pos", "Servidor del restaurante", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, PosServerService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, "local-pos").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Restaurant Pro · tableta principal")
            .setContentText("Debe permanecer encendida y conectada a la red del restaurante.")
            .setContentIntent(open).setOngoing(true).addAction(Notification.Action.Builder(null, "Detener", stop).build()).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(5510, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        else startForeground(5510, notification)
        val app = application as RestaurantApp
        scope.launch {
            val config = app.repo.dao.settings()
            if (config == null) { stopSelf(); return@launch }
            runCatching { app.server.start(config.port) }.onFailure { stopSelf() }
            if (!app.server.status.value.running) stopSelf()
        }
        return START_NOT_STICKY // no hidden restart after user stop/OS kill
    }
    override fun onDestroy() { (application as RestaurantApp).server.stop(); scope.cancel(); super.onDestroy() }
}

fun localIps(context: Context): List<String> {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    return cm.allNetworks.flatMap { network -> cm.getLinkProperties(network)?.linkAddresses.orEmpty() }
        .map { it.address }.filterIsInstance<Inet4Address>().filterNot { it.isLoopbackAddress }
        .mapNotNull { it.hostAddress }.distinct()
}
