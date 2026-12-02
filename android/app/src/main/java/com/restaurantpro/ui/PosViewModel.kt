package com.restaurantpro.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.restaurantpro.RestaurantApp
import com.restaurantpro.core.*
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import com.restaurantpro.network.*
import com.restaurantpro.printing.TicketRenderer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PosViewModel(application: Application) : AndroidViewModel(application) {
    val app = application as RestaurantApp
    val repo = app.repo
    val snapshot = MutableStateFlow(Snapshot())
    val loaded = MutableStateFlow(false)
    val deviceLoaded = MutableStateFlow(false)
    val actor = MutableStateFlow<Actor?>(null)
    val device = MutableStateFlow(DeviceConfig())
    val busy = MutableStateFlow(false)
    val notice = MutableStateFlow("")
    val cart = MutableStateFlow<List<CartLine>>(emptyList())
    val ticket = MutableStateFlow("")
    val remoteProducts = MutableStateFlow<List<Product>>(emptyList())
    val remoteTables = MutableStateFlow<List<DiningTable>>(emptyList())
    val remoteOrders = MutableStateFlow(JSONArray())
    val connection = MutableStateFlow("Sin conexión")
    val lan = LocalNetwork(app)
    val discoveredPrincipals = MutableStateFlow<List<WifiDiscovery.Principal>>(emptyList())
    val discovering = MutableStateFlow(false)
    val discoveryMessage = MutableStateFlow("")
    val remote = RemoteClient(app.deviceStore, lan)
    fun discoverPrincipals() {
        if (discovering.value) return
        discovering.value = true
        discoveredPrincipals.value = emptyList()
        discoveryMessage.value = "Buscando principales por Wi-Fi (10 segundos)…"
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val found = WifiDiscovery(app).search()
                discoveredPrincipals.value = found
                discoveryMessage.value = if (found.isEmpty()) "No se encontró una principal. Activa su servidor y verifica la misma red Wi-Fi. Si el router bloquea búsqueda multicast, escribe su IP y puerto manualmente." else "Selecciona tu principal. Después introduce token y usuario para autenticarte."
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { discoveryMessage.value = e.message ?: "Búsqueda no disponible. Usa IP y puerto manuales." }
            finally { discovering.value = false }
        }
    }
    private var polling: Job? = null
    init {
        viewModelScope.launch(Dispatchers.IO) {
            app.deviceStore.flow.collect { device.value = app.deviceStore.read(); deviceLoaded.value = true }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.dao.events().collect {
                try { snapshot.value = repo.snapshot(); loaded.value = true }
                catch (e: Exception) { notice.value = "No se pudo leer la base local. ${e.message}"; loaded.value = true }
            }
        }
    }
    fun perform(message: String = "Operación guardada", block: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try { block(); if (message.isNotBlank()) notice.value = message }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { notice.value = when(e) {
                is android.database.sqlite.SQLiteConstraintException -> "No se guardó: nombre duplicado o registro relacionado."
                is java.net.SocketTimeoutException, is java.net.ConnectException -> "No se recibió confirmación. Conserva el pendiente y reintenta con la misma operación."
                else -> e.message ?: "No se pudo completar la operación."
            } }
            finally { busy.value = false }
        }
    }
    fun requireActor(): Actor = requireNotNull(actor.value) { "Inicia sesión." }
    fun login(user: String, password: String, remember: Boolean = false) = perform("Sesión iniciada") {
        val userActor = repo.login(user, password)
        require(userActor.role == "admin") { "Para mesero/cocina elige su modo y conecta a la principal." }
        rememberLogin("principal", "", 5510, user, password, remember)
        actor.value = userActor
    }
    fun logout() { actor.value = null; remote.logout(); polling?.cancel(); cart.value = emptyList() }
    fun configure(name: String, currency: String, tax: Int, admin: String, password: String, tables: Int) = perform("Negocio configurado. Ya puedes registrar productos y abrir caja.") {
        repo.configure(name,currency,tax,admin,password,tables); actor.value = repo.login(admin,password)
    }
    fun mode(mode: String) = perform("") {
        require(app.deviceStore.read().pending.isBlank()) { "Resuelve la operación pendiente antes de cambiar de modo." }
        stopServer(); logout()
        app.deviceStore.save(app.deviceStore.read().copy(mode = mode))
    }
    fun theme(dark: Boolean) = perform("") { app.deviceStore.save(app.deviceStore.read().copy(dark = dark)) }
    fun add(product: Product) { cart.value = cart.value.toMutableList().apply {
        val index = indexOfFirst { it.productId == product.id && it.note.isBlank() && !it.kitchenSent }
        if (index < 0) add(CartLine(product.id, product.name, product.price)) else this[index] = this[index].copy(quantity = this[index].quantity + 1000)
    } }
    fun updateLine(index: Int, quantity: Long, note: String? = null) {
        cart.value = cart.value.toMutableList().apply {
            if (index !in indices) return
            if (quantity <= 0) removeAt(index) else this[index] = this[index].copy(quantity = quantity, note = note ?: this[index].note)
        }
    }
    fun preview(sale: Sale) = perform("") { ticket.value = TicketRenderer.render(sale, repo.dao.saleItems(sale.id), requireNotNull(repo.dao.settings())) }
    fun checkout(request: CheckoutRequest) = perform("Venta confirmada y guardada en esta tableta") {
        val prior = app.deviceStore.read()
        require(prior.pending.isBlank()) { "Primero confirma la venta pendiente." }
        app.deviceStore.save(prior.copy(pending = JSONObject().put("kind", "checkout").put("request", requestJson(request)).toString()))
        completeCheckout(request)
    }
    private suspend fun completeCheckout(request: CheckoutRequest) {
        val sale = repo.checkout(requireActor(), request)
        app.deviceStore.save(app.deviceStore.read().copy(pending = ""))
        cart.value = emptyList()
        ticket.value = TicketRenderer.render(sale, repo.dao.saleItems(sale.id), requireNotNull(repo.dao.settings()))
    }
    fun resolvePending() = perform("Operación confirmada") {
        val config = app.deviceStore.read()
        if (config.mode == "principal") completeCheckout(parseRequest(JSONObject(config.pending).getJSONObject("request")))
        else { remote.retryPending(config); cart.value = emptyList(); refreshRemote() }
    }
    fun cancelUncommittedCheckout() = perform("Borrador cancelado; no había venta registrada") {
        requireActor().requireAdmin()
        val config = app.deviceStore.read()
        val request = JSONObject(config.pending).getJSONObject("request")
        require(repo.dao.receipt("checkout:${request.getString("operationId")}") == null) { "La venta sí está registrada. Pulsa confirmar pendiente para recuperar su ticket." }
        app.deviceStore.save(config.copy(pending = ""))
    }
    fun remoteLogin(config: DeviceConfig, password: String, remember: Boolean = false) = perform("Conectado a la principal") {
        val stored = app.deviceStore.read()
        val connectionConfig = config.copy(pending = stored.pending, dark = stored.dark)
        remote.login(connectionConfig, password, persistConnection = false)
        try {
            refreshRemote(connectionConfig)
            rememberLogin(config.mode, config.host, config.port, config.user, password, remember)
            // Commit the destination only after the complete login succeeds. On failure,
            // keep both the existing connection and the current form (including its PIN).
            app.deviceStore.save(connectionConfig)
        } catch (e: Exception) { remote.logout(); throw e }
        actor.value = Actor(remote.userId, config.user, config.mode)
        polling?.cancel()
        polling = viewModelScope.launch(Dispatchers.IO) {
            var failures = 0
            while (isActive) {
                delay(if (failures == 0) 3000 else minOf(30000, 3000L * (failures + 1)))
                try { refreshRemote(); failures = 0 }
                catch (_: Exception) {
                    failures++; connection.value = "Desconectado · no se confirmó ningún envío"
                    if (remote.sessionToken.isBlank()) { actor.value = null; break }
                }
            }
        }
    }
    suspend fun refreshRemote(connectionConfig: DeviceConfig? = null) {
        val config = connectionConfig ?: app.deviceStore.read()
        val menu = remote.request(config, JSONObject().put("action", "menu"))
        val products = menu.getJSONArray("products")
        remoteProducts.value = (0 until products.length()).map { products.getJSONObject(it).let { p -> Product(p.getLong("id"), p.getString("name"), Decimal.money(p.get("price").toString())) } }
        val tables = remote.request(config, JSONObject().put("action", "tables")).getJSONArray("tables")
        remoteTables.value = (0 until tables.length()).map { tables.getJSONObject(it).let { t -> DiningTable(t.getLong("id"), t.getString("name"), t.optInt("seats",4)) } }
        remoteOrders.value = remote.request(config, JSONObject().put("action", "comandas").put("since_id",0).put("exclude_delivered",true)).getJSONArray("comandas")
        connection.value = "Conectado · ${config.host}:${config.port}"
    }
    fun sendRemote(table: String, note: String) = perform("Pedido confirmado por la tableta principal") {
        val payload = JSONObject().put("action", "new_comanda").put("operation_id", UUID.randomUUID().toString())
            .put("items", repo.cartJson(cart.value)).put("table",table).put("note",note).put("waiter_id",remote.userId)
        remote.sendOrder(app.deviceStore.read(),payload); cart.value = emptyList(); refreshRemote()
    }
    fun remoteStatus(id: Long, status: String, revision: Long) = perform("Estado confirmado por la principal") {
        remote.request(app.deviceStore.read(), JSONObject().put("action","set_status").put("id",id).put("status",status).put("expected_revision",revision)); refreshRemote()
    }
    fun startServer() = perform("Activación solicitada. Comprueba el estado y el puerto en Red.") {
        requireActor().requireAdmin()
        val config = requireNotNull(repo.dao.settings())
        require(config.networkToken.length >= 8) { "Guarda un token de red de al menos 8 caracteres antes de activar el servidor." }
        androidx.core.content.ContextCompat.startForegroundService(app, Intent(app, PosServerService::class.java))
    }
    private fun rememberLogin(mode: String, host: String, port: Int, user: String, password: String, remember: Boolean) {
        if (remember) app.credentials.save(mode, host, port, CredentialVault.Login(user, password))
        else app.credentials.forget(mode, host, port)
    }
    fun forgetLogin(mode: String, host: String, port: Int) = perform("") { app.credentials.forget(mode, host, port) }
    fun stopServer() { PosServerService.stop(app) }
    fun printTicket() = perform("Datos enviados a la impresora. Verifica la salida física antes de reimprimir.") {
        requireActor().requireAdmin()
        app.printer.print(ticket.value, requireNotNull(repo.dao.settings()))
    }
    private fun requestJson(r: CheckoutRequest) = JSONObject().put("operationId", r.operationId).put("orderType",r.orderType)
        .put("method",r.method).put("discount",r.discount).put("percentDiscount",r.percentDiscount).put("tip",r.tip).put("paid",r.paid ?: JSONObject.NULL)
        .put("customerId",r.customerId ?: JSONObject.NULL).put("waiter",r.waiter).put("table",r.table).put("note",r.note).put("sendKitchen",r.sendKitchen)
        .put("lines",JSONArray(r.lines.map { JSONObject().put("productId",it.productId).put("name",it.name).put("price",it.price).put("quantity",it.quantity).put("note",it.note).put("kitchenSent",it.kitchenSent) }))
    private fun parseRequest(r: JSONObject): CheckoutRequest {
        val lines = r.getJSONArray("lines")
        return CheckoutRequest(r.getString("operationId"), (0 until lines.length()).map { lines.getJSONObject(it).let { l -> CartLine(l.getLong("productId"),l.getString("name"),l.getLong("price"),l.getLong("quantity"),l.getString("note"),l.getBoolean("kitchenSent")) } },
            r.getString("orderType"),r.getString("method"),r.getLong("discount"),r.getBoolean("percentDiscount"),r.getLong("tip"),
            if (r.isNull("paid")) null else r.getLong("paid"), if (r.isNull("customerId")) null else r.getLong("customerId"),r.getString("waiter"),r.getString("table"),r.getString("note"),r.getBoolean("sendKitchen"))
    }
}
