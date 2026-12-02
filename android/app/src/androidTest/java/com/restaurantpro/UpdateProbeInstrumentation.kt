package com.restaurantpro

import android.app.Activity
import android.app.Instrumentation
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import com.restaurantpro.network.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Test APK only. Not a JUnit test: invoked explicitly between adb install -r steps. */
class UpdateProbeInstrumentation : Instrumentation() {
    private lateinit var options: Bundle
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); options = arguments ?: Bundle(); start() }
    override fun onStart() {
        val result = Bundle()
        try {
            // Instrumentation.onCreate starts its thread before Application.onCreate.
            // Wait for the main looper so repository/DataStore initialization is complete.
            waitForIdleSync()
            runBlocking {
                val app = targetContext.applicationContext as RestaurantApp
                val repo = app.repo
                val marker = File(targetContext.filesDir, "update-test-marker.json")
                val admin = Actor(0, "admin", "admin")
                @Suppress("DEPRECATION")
                val currentVersion = targetContext.packageManager.getPackageInfo(targetContext.packageName, 0).versionName
                check(currentVersion == options.getString("expectedVersion")) { "Versión instalada incorrecta" }
                when (options.getString("action")) {
                    "seed" -> {
                        // Never clear an existing restaurant to make the test pass.
                        check(repo.dao.settings() == null && !marker.exists()) { "El escenario exige una instalación de prueba vacía" }
                        repo.configure("UPDATE_TEST_ONLY", "$", 1600, "admin", "test-upgrade-only", 1)
                        repo.saveCustomer(admin, Customer(name = "Cliente persistente"))
                        repo.saveIngredient(admin, Ingredient(name = "Insumo persistente"))
                        repo.movement(admin, 1, "entrada", 10000, "Prueba actualización", expiration = "2035-01-01", lotNumber = "LOTE-UPGRADE")
                        val photo = File(targetContext.cacheDir, "update-photo.png")
                        val bitmap = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
                        photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
                        val image = app.images.import(Uri.fromFile(photo))
                        repo.saveProduct(admin, Product(name = "Producto persistente", price = 10000, image = image), listOf(Recipe(0, 1, 1000)))
                        repo.openCash(admin, 5000)
                        repo.checkout(admin, CheckoutRequest("update-test-sale", listOf(CartLine(1, "Producto persistente", 10000)), customerId = 1))
                        app.deviceStore.save(DeviceConfig(mode = "principal", dark = true, host = "192.168.1.20", token = "test-only-token"))
                        marker.writeText(JSONObject().put("image", image).put("imageHash", digest(app.images.file(image)!!)).toString())
                    }
                    "verify" -> {
                        check(marker.isFile) { "Se perdieron los archivos internos" }
                        val expected = JSONObject(marker.readText())
                        check(repo.dao.settings()?.name == "UPDATE_TEST_ONLY") { "Se perdió la configuración del restaurante" }
                        check(repo.dao.allCustomer().single().name == "Cliente persistente") { "Se perdieron los clientes" }
                        check(repo.dao.allProduct().single().name == "Producto persistente") { "Se perdió el catálogo" }
                        check(repo.dao.allSale().single().total == 11600L) { "Se perdieron las ventas" }
                        check(repo.dao.allSaleItem().size == 1 && repo.dao.allComanda().size == 1)
                        check(repo.dao.ingredient(1)?.stock == 9000L && repo.dao.allLot().single().number == "LOTE-UPGRADE") { "Se perdió el inventario" }
                        check(repo.dao.allMovement().size == 2 && repo.dao.recipe(1).size == 1)
                        check(app.images.available(expected.getString("image"))) { "Se perdió la foto" }
                        check(digest(app.images.file(expected.getString("image"))!!) == expected.getString("imageHash"))
                        val device = app.deviceStore.read()
                        check(device.dark && device.host == "192.168.1.20" && device.token == "test-only-token") { "Se perdió DataStore" }
                        check(repo.dao.receipt("checkout:update-test-sale") != null) { "Se perdió el recibo idempotente" }
                        repo.login("admin", "test-upgrade-only")
                    }
                    "cleanup" -> {
                        // Cleanup occurs only AFTER proof was recorded, for the welcome UI test.
                        check(marker.exists() && repo.dao.settings()?.name == "UPDATE_TEST_ONLY")
                        val image = JSONObject(marker.readText()).getString("image")
                        repo.db.clearAllTables()
                        app.deviceStore.save(DeviceConfig())
                        app.images.file(image)?.delete()
                        marker.delete()
                    }
                    else -> error("Acción de prueba desconocida")
                }
            }
            result.putString("stream", "UPDATE_PROBE_OK ${options.getString("action")}\n")
            finish(Activity.RESULT_OK, result)
        } catch (e: Throwable) {
            result.putString("stream", "UPDATE_PROBE_FAILED ${e.javaClass.simpleName}: ${e.message}\n")
            finish(Activity.RESULT_CANCELED, result)
        }
    }
    private fun digest(file: File) = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
}
