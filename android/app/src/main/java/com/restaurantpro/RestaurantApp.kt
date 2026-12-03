package com.restaurantpro

import android.app.Application
import androidx.room.Room
import androidx.work.*
import com.restaurantpro.backup.BackupManager
import com.restaurantpro.data.*
import com.restaurantpro.domain.PosRepository
import com.restaurantpro.network.*
import com.restaurantpro.printing.ThermalPrinter
import java.util.concurrent.TimeUnit

class RestaurantApp : Application() {
    lateinit var repo: PosRepository
        private set
    lateinit var images: ImageStore
        private set
    lateinit var backup: BackupManager
        private set
    lateinit var protocol: ProtocolHandler
        private set
    lateinit var server: LocalServer
        private set
    lateinit var printer: ThermalPrinter
        private set
    val credentials by lazy { CredentialVault(this) }
    lateinit var deviceStore: DeviceStore
        private set
    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(this, PosDatabase::class.java, "restaurant-pro.db")
            .setJournalMode(androidx.room.RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING).build()
        repo = PosRepository(db); images = ImageStore(this); backup = BackupManager(this, repo, images)
        protocol = ProtocolHandler(repo, images); server = LocalServer(protocol); printer = ThermalPrinter(this, images)
        deviceStore = DeviceStore(this)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily-local-backup", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build())
    }
}
class DailyBackupWorker(context: android.content.Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val app = applicationContext as RestaurantApp
        if (app.repo.dao.settings() != null) app.backup.automatic()
        Result.success()
    } catch (_: Exception) { if (runAttemptCount < 3) Result.retry() else Result.failure() }
}
