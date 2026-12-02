package com.restaurantpro.network

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.restaurantpro.MainActivity
import com.restaurantpro.RestaurantApp
import kotlinx.coroutines.*

class PosServerService : Service() {
    private lateinit var advertisement: PrincipalAdvertisement
    override fun onCreate() { super.onCreate(); advertisement = PrincipalAdvertisement(this) }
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
            else advertisement.start(config.name, app.server.status.value.port)
        }
        return START_NOT_STICKY // no hidden restart after user stop/OS kill
    }
    override fun onDestroy() { advertisement.stop(); (application as RestaurantApp).server.stop(); scope.cancel(); super.onDestroy() }
}
