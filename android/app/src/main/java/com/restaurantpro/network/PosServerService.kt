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
    companion object {
        private const val PREFS = "local-server-service"
        private fun wanted(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)
        fun stop(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).commit()
            context.stopService(Intent(context, PosServerService::class.java))
        }
        val sleepProtection = kotlinx.coroutines.flow.MutableStateFlow(false)
    }
    private lateinit var power: ServerPowerLocks
    private lateinit var advertisement: PrincipalAdvertisement
    override fun onCreate() { super.onCreate(); advertisement = PrincipalAdvertisement(this); power = ServerPowerLocks(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("enabled", false).commit()
            stopSelf(); return START_NOT_STICKY
        }
        if (intent == null && !wanted(this)) { stopSelf(); return START_NOT_STICKY }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("enabled", true).commit()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("local-pos", "Servidor del restaurante", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, PosServerService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, "local-pos").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Restaurant Pro · tableta principal")
            .setContentText("Servidor activo con pantalla apagada · Mantén el Wi-Fi conectado.")
            .setContentIntent(open).setOngoing(true).addAction(Notification.Action.Builder(null, "Detener", stop).build()).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(5510, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        else startForeground(5510, notification)
        val app = application as RestaurantApp
        scope.launch {
            try {
                val config = withContext(Dispatchers.IO) { app.repo.dao.settings() }
                check(config != null && config.networkToken.length >= 8 && app.deviceStore.read().mode == "principal")
                power.acquire()
                app.server.start(config.port)
                check(app.server.status.value.running)
                sleepProtection.value = power.held
                advertisement.start(config.name, app.server.status.value.port)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { withContext(Dispatchers.Main) { stopSelf() } }
        }
        // Restart after process reclamation, but not after explicit stop, force-stop or reboot.
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        advertisement.stop()
        (application as RestaurantApp).server.stop()
        power.release(); sleepProtection.value = false
        super.onDestroy()
    }
}
