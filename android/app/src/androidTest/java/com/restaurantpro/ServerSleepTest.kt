package com.restaurantpro

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.restaurantpro.core.WireLine
import com.restaurantpro.domain.Actor
import com.restaurantpro.network.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.Socket

class ServerSleepTest {
    private fun shell(command: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command).use {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(it).use { stream -> stream.readBytes() }
        }
    }
    @Test fun foregroundServerAnswersWithDisplayOffAndReleasesLocksOnStop() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<RestaurantApp>()
        val prior = app.deviceStore.read()
        check(app.repo.dao.settings() == null) { "Test requires a clean emulator; never clear a real restaurant" }
        val power = app.getSystemService(PowerManager::class.java)
        try {
            app.repo.configure("SLEEP_TEST_ONLY", "$", 1600, "admin", "sleep-test-password", 0)
            val settings = app.repo.dao.settings()!!
            app.repo.saveSettings(Actor(0, "admin", "admin"), settings.copy(networkToken = "test-sleep-token", port = 15545))
            app.deviceStore.save(prior.copy(mode = "principal"))
            ContextCompat.startForegroundService(app, Intent(app, PosServerService::class.java))
            withTimeout(10000) { while (!PosServerService.sleepProtection.value || !app.server.status.value.running) delay(100) }
            shell("input keyevent 223")
            withTimeout(5000) { while (power.isInteractive) delay(100) }
            repeat(3) {
                delay(2000)
                assertFalse(power.isInteractive)
                Socket("127.0.0.1", app.server.status.value.port).use { socket ->
                    socket.soTimeout = 5000
                    socket.getOutputStream().write("{\"action\":\"ping\",\"token\":\"test-sleep-token\"}\n".toByteArray())
                    val reply = JSONObject(WireLine.utf8(WireLine.read(socket.getInputStream().buffered())))
                    assertTrue(reply.getBoolean("ok"))
                }
                assertTrue(PosServerService.sleepProtection.value)
            }
            PosServerService.stop(app)
            withTimeout(5000) { while (PosServerService.sleepProtection.value || app.server.status.value.running) delay(100) }
        } finally {
            shell("input keyevent 224")
            PosServerService.stop(app)
            withTimeout(5000) { while (app.server.status.value.running) delay(100) }
            if (app.repo.dao.settings()?.name == "SLEEP_TEST_ONLY") app.repo.db.clearAllTables()
            app.deviceStore.save(prior)
        }
    }
}
