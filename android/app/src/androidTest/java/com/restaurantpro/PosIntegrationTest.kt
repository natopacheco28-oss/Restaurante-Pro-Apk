package com.restaurantpro

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.restaurantpro.backup.BackupManager
import com.restaurantpro.core.Decimal
import com.restaurantpro.core.WireLine
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import com.restaurantpro.network.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.net.Socket
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PosIntegrationTest {
    private lateinit var db: PosDatabase
    private lateinit var repo: PosRepository
    private lateinit var context: Context
    private lateinit var images: ImageStore
    private lateinit var handler: ProtocolHandler
    private val admin = Actor(0,"admin","admin")
    @Before fun setup() { runBlocking {
        context=ApplicationProvider.getApplicationContext()
        db=Room.inMemoryDatabaseBuilder(context,PosDatabase::class.java).build()
        repo=PosRepository(db);images=ImageStore(context);handler=ProtocolHandler(repo,images)
        repo.configure("Restaurante de prueba","$",1600,"admin","clave-local",0)
        val settings=repo.dao.settings()!!
        repo.saveSettings(admin,settings.copy(networkToken="test-network",legacyEnabled=true,loyaltyEnabled=true))
    } }
    @After fun close() { db.close() }
    private suspend fun seed(photo:Boolean=false) {
        repo.saveCategory(admin,Category(name="Comida"))
        var image=""
        if(photo) {
            val file=File(context.cacheDir,"test-product.jpg")
            val bitmap=Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888)
            file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,85,it)};bitmap.recycle()
            image=images.import(Uri.fromFile(file))
        }
        repo.saveProduct(admin,Product(name="Taco",price=10000,categoryId=1,image=image))
        repo.saveStaff(admin,Staff(name="Ana",normalizedName="",role="mesero"),"1234")
        repo.saveStaff(admin,Staff(name="Luis",normalizedName="",role="cocina"),"4321")
        repo.saveCustomer(admin,Customer(name="María",phone="9981234567"))
        repo.saveTable(admin,DiningTable(name="Mesa 1"))
        repo.createOrder(Actor(1,"Ana","mesero"),JSONArray("[{\"product_id\":1,\"name\":\"Taco\",\"qty\":1}]"),"Mesa 1","",1)
    }
    private fun subset(actual:Any?,expected:Any?) {
        when(expected) {
            is JSONObject -> expected.keys().forEach{key->assertTrue("Falta $key",(actual as JSONObject).has(key));subset(actual.get(key),expected.get(key))}
            is JSONArray -> {actual as JSONArray;assertEquals(expected.length(),actual.length());for(i in 0 until expected.length())subset(actual.get(i),expected.get(i))}
            is Number -> assertEquals(expected.toDouble(),(actual as Number).toDouble(),0.0001)
            else -> assertEquals(expected,actual)
        }
    }
    @Test fun legacyNineteenActionsCorpus() { runBlocking {
        val corpus=JSONArray(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().context.assets.open("legacy-corpus.json").bufferedReader().readText())
        for(i in 0 until corpus.length()) {
            if(i>0){db.close();db=Room.inMemoryDatabaseBuilder(context,PosDatabase::class.java).build();repo=PosRepository(db);handler=ProtocolHandler(repo,images);repo.configure("Restaurante de prueba","$",1600,"admin","clave-local",0);repo.saveSettings(admin,repo.dao.settings()!!.copy(networkToken="test-network",legacyEnabled=true))}
            seed(true)
            val c=corpus.getJSONObject(i);val request=c.getJSONObject("request").put("token","test-network")
            val reply=handler.handle(request,"192.168.10.2")
            subset(reply,c.getJSONObject("expected"));assertTrue(reply.toString().toByteArray().size+1<=65536)
        }
    } }
    @Test fun atomicSalePointsInventoryAndKitchen() { runBlocking {
        seed();repo.openCash(admin,50000)
        repo.saveIngredient(admin,Ingredient(name="Tortilla"));repo.movement(admin,1,"entrada",10000,"Inicial")
        repo.saveProduct(admin,repo.dao.product(1)!!,listOf(Recipe(1,1,2000)))
        val request=CheckoutRequest("operation-123",listOf(CartLine(1,"Taco",10000,2000)),customerId=1)
        val sale=repo.checkout(admin,request)
        assertEquals(23200L,sale.total);assertEquals(6000L,repo.dao.ingredient(1)!!.stock)
        assertEquals(2L,repo.dao.customer(1)!!.points);assertEquals(1,repo.dao.allPointsEntry().size)
        assertEquals(sale.id,repo.dao.allComanda().last().saleId)
        assertEquals(sale.id,repo.checkout(admin,request).id)
        assertEquals(1,repo.dao.allSale().size);assertEquals(6000L,repo.dao.ingredient(1)!!.stock)
    } }
    @Test fun failureRollsBackEntireSale() { runBlocking {
        seed();repo.openCash(admin,0);repo.saveIngredient(admin,Ingredient(name="Tortilla"))
        repo.saveProduct(admin,repo.dao.product(1)!!,listOf(Recipe(1,1,2000)))
        val beforeOrders=repo.dao.allComanda().size
        assertTrue(runCatching{repo.checkout(admin,CheckoutRequest("rollback-123",listOf(CartLine(1,"Taco",10000)),customerId=1))}.isFailure)
        assertTrue(repo.dao.allSale().isEmpty());assertTrue(repo.dao.allPointsEntry().isEmpty());assertTrue(repo.dao.allSaleItem().isEmpty())
        assertEquals(beforeOrders,repo.dao.allComanda().size);assertNull(repo.dao.receipt("checkout:rollback-123"))
    } }
    @Test fun pointsWriteFailureRollsBackSaleAndRecipe() { runBlocking {
        seed();repo.openCash(admin,0);repo.saveIngredient(admin,Ingredient(name="Tortilla"));repo.movement(admin,1,"entrada",10000,"Inicial")
        repo.saveProduct(admin,repo.dao.product(1)!!,listOf(Recipe(1,1,2000)))
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_points BEFORE INSERT ON customer_points BEGIN SELECT RAISE(ABORT,'test failure'); END")
        assertTrue(runCatching{repo.checkout(admin,CheckoutRequest("points-fail-1",listOf(CartLine(1,"Taco",10000)),customerId=1))}.isFailure)
        assertTrue(repo.dao.allSale().isEmpty());assertEquals(10000L,repo.dao.ingredient(1)!!.stock);assertEquals(0L,repo.dao.customer(1)!!.points)
    } }
    @Test fun concurrentOrderCreationReturnsDistinctIdsAndDeduplicates() { runBlocking {
        seed();val user=Actor(1,"Ana","mesero");val items=JSONArray("[{\"name\":\"Taco\"}]")
        val ids=(1..12).map{n->async(Dispatchers.IO){repo.createOrder(user,items,"Mesa 1","",operationId="operation-$n",requestHash="hash-$n").id}}.awaitAll()
        assertEquals(12,ids.distinct().size)
        val id=repo.createOrder(user,items,"Mesa 1","",operationId="operation-1",requestHash="hash-1").id
        assertTrue(id in ids)
        assertTrue(runCatching{repo.createOrder(user,items,"Mesa 1","",operationId="operation-1",requestHash="changed")}.isFailure)
    } }
    @Test fun statusConflictsAreExplicit() { runBlocking {
        seed();repo.setStatus(Actor(2,"Luis","cocina"),1,"en_preparacion",1)
        assertTrue(runCatching{repo.setStatus(Actor(2,"Luis","cocina"),1,"lista",1)}.isFailure)
        assertEquals("en_preparacion",repo.dao.comanda(1)!!.status)
    } }
    @Test fun fefoAndPurchaseReceiptOnlyOnce() { runBlocking {
        repo.saveIngredient(admin,Ingredient(name="Carne",minimum=2000,ideal=8000))
        repo.movement(admin,1,"entrada",3000,"Entrada",expiration="2030-02-01",lotNumber="late")
        repo.movement(admin,1,"entrada",2000,"Entrada",expiration="2030-01-01",lotNumber="early")
        repo.movement(admin,1,"salida",4000,"Salida")
        assertEquals(0L,repo.dao.allLot().find{it.number=="early"}!!.quantity)
        assertEquals(1000L,repo.dao.ingredient(1)!!.stock)
        val id=repo.suggestedPurchase(admin)
        coroutineScope {(1..2).map{async(Dispatchers.IO){runCatching{repo.receivePurchase(admin,id)}}}.awaitAll()}
        assertEquals(8000L,repo.dao.ingredient(1)!!.stock)
    } }
    @Test fun ownershipResetPreservesSharedOrdersAndSales() { runBlocking {
        seed();repo.createOrder(admin,JSONArray("[{\"name\":\"Local\"}]"),"Mesa 1","",1)
        repo.setStatus(Actor(2,"Luis","cocina"),2,"lista")
        assertEquals(1,repo.resetUserData(admin,1,"mesero"));assertEquals(0,repo.resetUserData(admin,1,"mesero"))
        assertEquals(1,repo.dao.allComanda().size);assertEquals(2L,repo.dao.comanda(2)!!.kitchenId)
    } }
    @Test fun secureModeRequiresRealSessionNotDeclaredId() { runBlocking {
        seed();repo.saveSettings(admin,repo.dao.settings()!!.copy(legacyEnabled=false))
        val spoof=handler.handle(JSONObject("{\"action\":\"set_status\",\"id\":1,\"status\":\"cancelada\",\"user_id\":2,\"role\":\"cocina\",\"token\":\"test-network\"}"),"192.168.10.99")
        assertFalse(spoof.getBoolean("ok"));assertEquals("pendiente",repo.dao.comanda(1)!!.status)
        val login=handler.handle(JSONObject("{\"action\":\"login\",\"role\":\"cocina\",\"user\":\"Luis\",\"pin\":\"4321\",\"token\":\"test-network\"}"),"192.168.10.99")
        assertTrue(login.getBoolean("ok"))
        val reply=handler.handle(JSONObject().put("action","set_status").put("id",1).put("status","lista").put("token","test-network").put("session_token",login.getString("session_token")),"192.168.10.99")
        assertTrue(reply.getBoolean("ok"))
    } }
    @Test fun tcpRealLoopbackAndMalformedFrame() { runBlocking {
        val server=LocalServer(handler)
        try {
            server.start(15510);assertTrue(server.status.value.running)
            Socket("127.0.0.1",server.status.value.port).use{s->s.soTimeout=3000;s.getOutputStream().write("{\"action\":\"ping\",\"token\":\"test-network\"}\n{}\n".toByteArray());val reply=JSONObject(WireLine.utf8(WireLine.read(s.getInputStream())));assertTrue(reply.getBoolean("ok"))}
            Socket("127.0.0.1",server.status.value.port).use{s->s.soTimeout=3000;s.getOutputStream().write("{}".toByteArray());s.shutdownOutput();assertFalse(JSONObject(WireLine.utf8(WireLine.read(s.getInputStream()))).getBoolean("ok"))}
        } finally {server.stop()}
    } }
    @Test fun discoveryAnnouncementUsesActualListeningPortWithoutCredentials() {
        val info = principalAnnouncement("Restaurante de prueba", 5513)
        assertEquals(5513, info.port)
        assertEquals(WifiDiscovery.TYPE, info.serviceType)
        assertTrue(info.serviceName.startsWith("Restaurant Pro - "))
        assertEquals(setOf("protocol"), info.attributes.keys)
    }
    @Test fun androidLanSocketConnectsUsingDetectedInterface() { runBlocking {
        val lan = LocalNetwork(context)
        val addresses = lan.addresses()
        assertTrue("El emulador debe exponer una interfaz LAN Ethernet/Wi-Fi", addresses.isNotEmpty())
        val server = LocalServer(handler)
        try {
            server.start(15520)
            lan.connect(addresses.first().ip, server.status.value.port).use { socket ->
                socket.getOutputStream().write("{\"action\":\"ping\",\"token\":\"test-network\"}\n".toByteArray())
                val reply = JSONObject(WireLine.utf8(WireLine.read(socket.getInputStream())))
                assertTrue(reply.getBoolean("ok"))
                assertEquals("Restaurante Pro", reply.getString("app"))
            }
        } finally { server.stop() }
    } }
    @Test fun remoteLoginAndMenuUseTheLanConnector() { runBlocking {
        seed()
        val store = DeviceStore(context)
        val previous = store.read()
        val server = LocalServer(handler)
        val calls = java.util.concurrent.atomic.AtomicInteger()
        try {
            server.start(15530)
            val remote = RemoteClient(store, LanConnector { host, port ->
                assertEquals("100.64.2.10", host)
                assertEquals(server.status.value.port, port)
                calls.incrementAndGet()
                // Controlled transport fixture. Production uses LocalNetwork, never loopback.
                Socket("127.0.0.1", port).apply { soTimeout = 3000 }
            })
            val config = DeviceConfig(mode="mesero", host="100.64.2.10", port=server.status.value.port, token="test-network", user="Ana")
            remote.login(config, "1234")
            assertTrue(remote.sessionToken.isNotBlank())
            val reply = remote.request(config, JSONObject().put("action", "menu"))
            assertTrue(reply.getBoolean("ok"))
            assertEquals(1, reply.getJSONArray("products").length())
            assertEquals(2, calls.get())
        } finally { server.stop(); store.save(previous) }
    } }
    @Test fun sharedTabletAuthenticatesDifferentStaffAndRolesWithoutReconfiguringOrLosingPending() { runBlocking {
        seed()
        repo.saveStaff(admin, Staff(name="Bea", normalizedName="", role="mesero"), "5678")
        val store = DeviceStore(context)
        val previous = store.read()
        val server = LocalServer(handler)
        try {
            server.start(15532)
            val remote = RemoteClient(store, LanConnector { _, port -> Socket("127.0.0.1", port).apply {soTimeout = 10000} })
            val config = DeviceConfig(mode="mesero", host="192.168.44.8", port=server.status.value.port, token="test-network", user="Ana")
            remote.login(config, "1234", persistConnection = false)
            assertEquals(previous, store.read())
            remote.logout()
            remote.login(config, "1234")
            assertEquals(1L, remote.userId)
            val firstSession = remote.sessionToken
            remote.logout()
            val pending = JSONObject().put("host",config.host).put("port",config.port).put("user_id",1)
                .put("request",JSONObject().put("action","new_comanda").put("operation_id","shared-tablet-pending")).toString()
            remote.login(config.copy(user="Bea", pending=pending), "5678")
            assertEquals(3L, remote.userId)
            assertNotEquals(firstSession, remote.sessionToken)
            assertEquals(pending, store.read().pending)
            assertTrue(runCatching {remote.retryPending(store.read())}.isFailure)
            assertEquals(pending, store.read().pending)
            remote.logout()
            remote.login(store.read().copy(mode="cocina", user="Luis"), "4321")
            assertEquals(2L, remote.userId)
            assertEquals("cocina", store.read().mode)
            assertEquals(config.host, store.read().host)
            assertEquals(config.port, store.read().port)
            assertEquals(config.token, store.read().token)
            assertEquals(pending, store.read().pending)
            assertTrue(store.read().hasRemoteConnection)
        } finally {server.stop(); store.save(previous)}
    } }
    @Test fun slowLoginBeyondLegacyTimeoutStillAuthenticatesAndWrongPinClearsSession() { runBlocking {
        seed()
        val store = DeviceStore(context)
        val previous = store.read()
        val server = LocalServer(handler)
        try {
            server.start(15531)
            val remote = RemoteClient(store, LanConnector { _, port ->
                Socket("127.0.0.1", port).apply { soTimeout = 10000 }
            })
            val config = DeviceConfig(mode="mesero", host="192.168.1.20", port=server.status.value.port, token="test-network", user="Ana")
            remote.login(config, "1234")
            assertTrue(remote.sessionToken.isNotBlank())
            assertTrue(runCatching { remote.login(config, "wrong-pin") }.isFailure)
            assertTrue(remote.sessionToken.isBlank())
            assertEquals(0L, remote.userId)
            // A controlled TCP peer waits longer than the normal 10s frame timeout.
            java.net.ServerSocket(0).use { delayed ->
                val peer = async(Dispatchers.IO) {
                    delayed.accept().use { socket ->
                        WireLine.read(socket.getInputStream().buffered())
                        delay(11000)
                        socket.getOutputStream().write("{\"ok\":true,\"session_token\":\"slow-test-session\",\"user\":{\"id\":1}}\n".toByteArray())
                    }
                }
                val slow = RemoteClient(store, LanConnector { _, _ -> Socket("127.0.0.1", delayed.localPort).apply { soTimeout = 10000 } })
                slow.login(config, "1234")
                assertEquals("slow-test-session", slow.sessionToken)
                peer.await()
            }
        } finally { server.stop(); store.save(previous) }
    } }
    @Test fun backupIncludesWalMediaSettingsAndRejectsWrongPassword() { runBlocking {
        seed(true);repo.openCash(admin,0);repo.checkout(admin,CheckoutRequest("backup-sale-1",listOf(CartLine(1,"Taco",10000)),customerId=1))
        val backup=BackupManager(context,repo,images);val bytes=backup.export(admin,"backup-password")
        repo.saveProduct(admin,repo.dao.product(1)!!.copy(name="Cambiado"))
        assertTrue(runCatching{backup.restore(admin,bytes,"incorrect")}.isFailure)
        assertEquals("Cambiado",repo.dao.product(1)!!.name)
        backup.restore(admin,bytes,"backup-password")
        assertEquals("Taco",repo.dao.product(1)!!.name);assertEquals(1,repo.dao.allSale().size);assertEquals(1L,repo.dao.customer(1)!!.points)
        assertTrue(images.available(repo.dao.product(1)!!.image))
    } }
}
