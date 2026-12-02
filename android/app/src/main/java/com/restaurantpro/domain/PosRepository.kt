package com.restaurantpro.domain

import androidx.room.withTransaction
import com.restaurantpro.core.*
import com.restaurantpro.data.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.math.BigDecimal
import java.math.RoundingMode

val ORDER_TYPES = setOf("mesa", "llevar", "domicilio")
val PAYMENT_METHODS = setOf("efectivo", "tarjeta", "transferencia")
val STATUSES = listOf("pendiente", "en_preparacion", "lista", "entregada", "cancelada")
val STATUS_LABELS = listOf("Pendiente", "En preparación", "Lista para servir", "Entregada", "Cancelada")

data class CartLine(val productId: Long, val name: String, val price: Long, val quantity: Long = 1000,
                    val note: String = "", val kitchenSent: Boolean = false)
data class CheckoutRequest(val operationId: String, val lines: List<CartLine>, val orderType: String = "mesa",
    val method: String = "efectivo", val discount: Long = 0, val percentDiscount: Boolean = false, val tip: Long = 0,
    val paid: Long? = null, val customerId: Long? = null, val waiter: String = "", val table: String = "",
    val note: String = "", val sendKitchen: Boolean = true)

data class Snapshot(val settings: BusinessSettings? = null, val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(), val ingredients: List<Ingredient> = emptyList(),
    val lots: List<Lot> = emptyList(), val movements: List<Movement> = emptyList(), val customers: List<Customer> = emptyList(),
    val staff: List<Staff> = emptyList(), val tables: List<DiningTable> = emptyList(), val cash: CashSession? = null,
    val sales: List<Sale> = emptyList(), val comandas: List<Comanda> = emptyList(), val suppliers: List<Supplier> = emptyList(),
    val expenses: List<Expense> = emptyList(), val purchases: List<Purchase> = emptyList(),
    val purchaseItems: List<PurchaseItem> = emptyList(), val points: List<PointsEntry> = emptyList(),
    val audit: List<AuditEntry> = emptyList(), val dismissals: List<AlertDismissal> = emptyList())

class PosRepository(val db: PosDatabase) {
    val dao = db.dao()
    /** All writes and backup/import share a gate; Room remains the transaction authority. */
    val maintenanceGate = Mutex()
    val loginLimiter = LoginLimiter()
    suspend fun snapshot(): Snapshot = db.withTransaction {
        Snapshot(dao.settings(), dao.allProduct(), dao.allCategory(), dao.allIngredient(), dao.allLot(),
            dao.allMovement(), dao.allCustomer(), dao.allStaff(), dao.allDiningTable(), dao.openSession(), dao.allSale(),
            dao.allComanda(), dao.allSupplier(), dao.allExpense(), dao.allPurchase(), dao.allPurchaseItem(),
            dao.allPointsEntry(), dao.allAuditEntry().takeLast(500).reversed(), dao.allAlertDismissal())
    }
    suspend fun <T> write(actor: Actor, action: String, detail: String = "", block: suspend () -> T): T = maintenanceGate.withLock {
        db.withTransaction {
            if (actor.role != "admin" && actor.id > 0) {
                val user = dao.staff(actor.id)
                require(user != null && user.active && user.role == actor.role) { "Sesión revocada. Vuelve a iniciar sesión." }
            }
            val result = block()
            dao.save(AuditEntry(action = action, actor = actor.name, detail = detail.take(500)))
            result
        }
    }
    suspend fun configure(name: String, currency: String, tax: Int, admin: String, password: String, tables: Int) {
        require(name.trim().length >= 2 && admin.trim().length >= 2) { "Escribe el negocio y el administrador." }
        require(tax in 0..10000 && tables in 0..200 && currency.isNotBlank()) { "Impuesto, moneda o mesas inválidos." }
        val hash = Passwords.hash(password)
        write(Actor(0, admin, "admin"), "setup") {
            require(dao.settings() == null) { "El negocio ya está configurado." }
            dao.save(BusinessSettings(name = name.trim(), currency = currency.trim(), taxBasisPoints = tax, adminName = admin.trim(), adminHash = hash))
            repeat(tables) { dao.save(DiningTable(name = "Mesa ${it + 1}")) }
        }
    }
    suspend fun login(name: String, password: String, source: String = "local"): Actor {
        loginLimiter.check(source)
        val settings = requireNotNull(dao.settings()) { "Configura el negocio primero." }
        if (Passwords.normalize(name) == Passwords.normalize(settings.adminName) && Passwords.verify(password, settings.adminHash)) {
            loginLimiter.success(source)
            return Actor(0, settings.adminName, "admin")
        }
        val staff = dao.allStaff().find { it.active && it.normalizedName == Passwords.normalize(name) }
        if (staff != null && (staff.pinHash.isEmpty() && password.isEmpty() || Passwords.verify(password, staff.pinHash))) {
            loginLimiter.success(source)
            return Actor(staff.id, staff.name, staff.role)
        }
        loginLimiter.failed(source)
        error("Usuario o clave incorrectos.")
    }
    suspend fun saveSettings(actor: Actor, settings: BusinessSettings) {
        actor.requireAdmin()
        require(settings.name.isNotBlank() && settings.taxBasisPoints in 0..10000 && settings.port in 1024..65535)
        require(settings.centsPerPoint > 0 && settings.pointValue > 0 && settings.paperWidth in setOf(32, 48))
        require(!settings.legacyEnabled || settings.networkToken.length >= 8) { "El modo compatible necesita un token de red de al menos 8 caracteres." }
        write(actor, "settings") { dao.save(settings) }
    }
    suspend fun changePassword(actor: Actor, old: String, new: String) {
        actor.requireAdmin()
        val settings = requireNotNull(dao.settings())
        require(Passwords.verify(old, settings.adminHash)) { "Clave actual incorrecta." }
        val hash = Passwords.hash(new)
        write(actor, "password_changed") { dao.save(settings.copy(adminHash = hash)) }
    }
    suspend fun saveCategory(actor: Actor, value: Category) {
        actor.requireAdmin(); require(value.name.trim().isNotEmpty()) { "Nombre obligatorio." }
        write(actor, "category", value.name) { dao.save(value.copy(name = value.name.trim())) }
    }
    suspend fun saveProduct(actor: Actor, value: Product, recipe: List<Recipe>? = null): Long {
        actor.requireAdmin(); require(value.name.trim().isNotEmpty() && value.price >= 0) { "Nombre o precio inválidos." }
        return write(actor, "product", value.name) {
            val inserted = dao.save(value.copy(name = value.name.trim(), updatedAt = now()))
            val id = if (value.id == 0L) inserted else value.id
            if (recipe != null) {
                require(recipe.map { it.ingredientId }.distinct().size == recipe.size && recipe.all { it.quantity > 0 }) { "Receta inválida." }
                dao.clearRecipe(id)
                recipe.forEach { dao.save(it.copy(productId = id)) }
            }
            id
        }
    }
    suspend fun delete(actor: Actor, type: String, id: Long) {
        actor.requireAdmin()
        write(actor, "delete_$type", id.toString()) {
            when (type) {
                "product" -> dao.deleteProduct(id)
                "category" -> dao.deleteCategory(id)
                "table" -> dao.deleteTable(id)
                "customer" -> { dao.unlinkCustomerSales(id); dao.unlinkCustomerOrders(id); dao.deleteCustomer(id) }
                "staff" -> { dao.deleteOwned(id); dao.unlinkWaiter(id); dao.unlinkKitchen(id); dao.deleteStaff(id) }
                "supplier" -> { dao.allExpense().filter { it.supplierId == id }.forEach { dao.save(it.copy(supplierId = null)) }; dao.deleteSupplier(id) }
                "expense" -> dao.deleteExpense(id)
                "purchase" -> { require(dao.purchase(id)?.status == "pendiente") { "No se borra una compra recibida." }; dao.deletePurchase(id) }
                else -> error("Operación no permitida.")
            }
        }
    }
    suspend fun saveIngredient(actor: Actor, value: Ingredient) {
        actor.requireAdmin()
        require(value.name.isNotBlank() && value.minimum >= 0 && value.ideal >= 0 && value.cost >= 0 && value.warningDays >= 0)
        write(actor, "ingredient", value.name) {
            val stock = if (value.id == 0L) 0 else requireNotNull(dao.ingredient(value.id)).stock
            dao.save(value.copy(stock = stock))
        }
    }
    suspend fun movement(actor: Actor, ingredientId: Long, type: String, quantity: Long, reason: String,
                         cost: Long? = null, expiration: String? = null, lotNumber: String = "", forceLotId: Long? = null) {
        actor.requireAdmin()
        require(reason.isNotBlank()) { "Escribe un motivo para el kardex." }
        write(actor, "movement_$type", "$ingredientId: $reason") { movementInternal(actor, ingredientId, type, quantity, reason, cost, expiration, lotNumber, forceLotId) }
    }
    private suspend fun movementInternal(actor: Actor, ingredientId: Long, type: String, quantity: Long, reason: String,
        cost: Long? = null, expiration: String? = null, lotNumber: String = "", forceLotId: Long? = null, saleId: Long? = null) {
        val ingredient = requireNotNull(dao.ingredient(ingredientId)) { "Insumo inexistente." }
        require(type in setOf("entrada", "salida", "merma", "ajuste", "venta"))
        require(if (type == "ajuste") quantity >= 0 else quantity > 0) { "Cantidad inválida." }
        require(cost == null || cost >= 0)
        if (expiration != null) require(!LocalDate.parse(expiration).isBefore(LocalDate.now())) { "La caducidad es anterior a hoy." }
        val delta = when (type) { "entrada" -> quantity; "ajuste" -> quantity - ingredient.stock; else -> -quantity }
        val stock = Math.addExact(ingredient.stock, delta)
        val allowNegative = type == "venta" && dao.settings()?.allowNegativeStock == true
        require(stock >= 0 || allowNegative) { "Stock insuficiente: ${ingredient.name}." }
        dao.save(ingredient.copy(stock = stock))
        if (delta >= 0) {
            val lotId = if (delta > 0) dao.save(Lot(ingredientId = ingredientId, number = lotNumber.ifBlank { "L-${java.util.UUID.randomUUID().toString().take(8)}" },
                expiration = expiration, quantity = delta, cost = cost ?: ingredient.cost, supplier = ingredient.supplier)) else null
            dao.save(Movement(ingredientId = ingredientId, type = type, quantity = delta, stockAfter = stock,
                lotId = lotId, unitCost = cost ?: ingredient.cost, reason = reason, user = actor.name, saleId = saleId))
        } else {
            val lots = dao.lots(ingredientId).filter { forceLotId == null || it.id == forceLotId }
            val allocations = Fefo.allocate(lots.map { StockLot(it.id, it.quantity, it.expiration?.let(LocalDate::parse)) }, -delta, allowNegative)
            allocations.forEach { allocation ->
                val lot = lots.find { it.id == allocation.lotId }
                if (lot != null) dao.save(lot.copy(quantity = lot.quantity - allocation.quantity))
                dao.save(Movement(ingredientId = ingredientId, type = type, quantity = -allocation.quantity, stockAfter = stock,
                    lotId = lot?.id, unitCost = cost ?: lot?.cost ?: ingredient.cost, reason = reason, user = actor.name, saleId = saleId))
            }
        }
    }
    suspend fun openCash(actor: Actor, fund: Long) {
        actor.requireAdmin(); require(fund >= 0)
        write(actor, "cash_open") { require(dao.openSession() == null) { "Ya hay una caja abierta." }; dao.save(CashSession(initialFund = fund, operator = actor.name)) }
    }
    suspend fun closeCash(actor: Actor, counted: Long, note: String) {
        actor.requireAdmin(); require(counted >= 0)
        write(actor, "cash_close") {
            val session = requireNotNull(dao.openSession()) { "No hay caja abierta." }
            val expected = Math.addExact(session.initialFund, dao.sessionSales(session.id).filter { it.method == "efectivo" }.sumOf { it.total })
            dao.save(session.copy(closedAt = now(), counted = counted, expected = expected, difference = counted - expected, note = note))
        }
    }
    suspend fun checkout(actor: Actor, request: CheckoutRequest): Sale {
        actor.requireAdmin()
        require(request.operationId.length in 8..100 && request.orderType in ORDER_TYPES && request.method in PAYMENT_METHODS)
        val key = "checkout:${request.operationId}"
        val hash = Passwords.digest(request.toString())
        return write(actor, "checkout", request.operationId) {
            dao.receipt(key)?.let { receipt ->
                require(receipt.requestHash == hash) { "Identificador de operación reutilizado con otros datos." }
                return@write requireNotNull(dao.sale(receipt.response.toLong()))
            }
            val settings = requireNotNull(dao.settings())
            val session = requireNotNull(dao.openSession()) { "Abre la caja para vender." }
            val lines = request.lines.map { line ->
                val product = requireNotNull(dao.product(line.productId)) { "Producto no disponible." }
                require(product.available) { "${product.name} no está disponible." }
                line.copy(name = product.name, price = product.price)
            }
            val totals = CheckoutMath.calculate(lines.map { PricedLine(it.price, it.quantity) }, request.discount, request.percentDiscount, settings.taxBasisPoints, request.tip)
            val paid = request.paid ?: totals.total
            require(paid >= 0 && (request.method != "efectivo" || paid >= totals.total)) { "El efectivo es menor al total." }
            val customer = request.customerId?.let { requireNotNull(dao.customer(it)) { "Cliente inexistente." } }
            val earned = if (settings.loyaltyEnabled && customer != null) totals.total / settings.centsPerPoint else 0
            val sale = Sale(sessionId = session.id, orderType = request.orderType, method = request.method, subtotal = totals.subtotal,
                discount = totals.discount, tax = totals.tax, tip = totals.tip, total = totals.total, paid = paid,
                change = if (request.method == "efectivo") (paid - totals.total).coerceAtLeast(0) else 0,
                customerId = customer?.id, customerName = customer?.name ?: "", waiter = request.waiter, tableName = request.table, note = request.note,
                pointsEarned = earned, pointsBalance = (customer?.points ?: 0) + earned, taxBasisPoints = settings.taxBasisPoints,
                ticketSettings = JSONObject().put("name", settings.name).put("currency", settings.currency).put("phone", settings.phone)
                    .put("footer", settings.footer).put("point_value", settings.pointValue).toString())
            val saleId = dao.save(sale)
            lines.forEach { line ->
                dao.save(SaleItem(saleId = saleId, productId = line.productId, name = line.name, price = line.price, quantity = line.quantity, note = line.note))
                dao.recipe(line.productId).forEach { recipe ->
                    val consumed = BigDecimal.valueOf(recipe.quantity).multiply(BigDecimal.valueOf(line.quantity, 3))
                        .setScale(0, RoundingMode.HALF_EVEN).longValueExact()
                    if (consumed > 0) movementInternal(actor, recipe.ingredientId, "venta", consumed, "Venta #$saleId", saleId = saleId)
                }
            }
            if (customer != null && earned > 0) {
                dao.save(customer.copy(points = Math.addExact(customer.points, earned), earnedTotal = Math.addExact(customer.earnedTotal, earned)))
                dao.save(PointsEntry(customerId = customer.id, saleId = saleId, delta = earned, balance = customer.points + earned, concept = "Compra"))
            }
            val pending = lines.filterNot { it.kitchenSent }
            if (request.sendKitchen && pending.isNotEmpty()) {
                dao.save(Comanda(waiter = request.waiter, tableName = request.table, note = "Pagada · venta #$saleId · ${request.note}",
                    items = cartJson(pending).toString(), device = "Android principal", customerId = customer?.id, saleId = saleId))
            }
            dao.save(OperationReceipt(key, hash, saleId.toString()))
            sale.copy(id = saleId)
        }
    }
    fun cartJson(lines: List<CartLine>): JSONArray = JSONArray().apply {
        lines.forEach { put(JSONObject().put("product_id", it.productId).put("name", it.name).put("qty", it.quantity / 1000.0).put("note", it.note)) }
    }
    suspend fun saveCustomer(actor: Actor, value: Customer): Long {
        require(actor.role in setOf("admin", "mesero")) { "Acceso no autorizado." }
        return write(actor, "customer", value.name) { registerCustomerInternal(value) }
    }
    private suspend fun registerCustomerInternal(value: Customer): Long {
        require(value.name.trim().length >= 2) { "El nombre necesita al menos 2 caracteres." }
        val phone = value.phone.filter(Char::isDigit)
        require(phone.isEmpty() || phone.length >= 7) { "Teléfono inválido." }
        val existing = dao.allCustomer().find { it.id != value.id && phone.isNotBlank() && it.phone == phone }
        require(existing == null || value.id == 0L) { "Teléfono utilizado por otro cliente." }
        val reuse = if (value.id == 0L) existing ?: dao.allCustomer().find { it.name.equals(value.name.trim(), true) } else dao.customer(value.id)
        val target = value.copy(id = reuse?.id ?: value.id, phone = phone, name = value.name.trim(), points = reuse?.points ?: 0, earnedTotal = reuse?.earnedTotal ?: 0)
        val inserted = dao.save(target)
        return if (target.id == 0L) inserted else target.id
    }
    suspend fun adjustPoints(actor: Actor, id: Long, delta: Long, reason: String) {
        actor.requireAdmin(); require(reason.isNotBlank())
        write(actor, "points_adjustment", reason) {
            val customer = requireNotNull(dao.customer(id))
            val balance = Math.addExact(customer.points, delta).coerceAtLeast(0)
            val actual = balance - customer.points
            dao.save(customer.copy(points = balance, earnedTotal = customer.earnedTotal + actual.coerceAtLeast(0)))
            dao.save(PointsEntry(customerId = id, delta = actual, balance = balance, concept = reason))
        }
    }
    suspend fun saveStaff(actor: Actor, value: Staff, pin: String? = null) {
        actor.requireAdmin()
        require(value.name.trim().length >= 2 && value.role in setOf("mesero", "cocina"))
        require(pin == null || pin.isEmpty() || pin.length in 4..6 && pin.all(Char::isDigit)) { "PIN de 4 a 6 dígitos." }
        val hash = if (pin == null) value.pinHash else if (pin.isEmpty()) "" else Passwords.hash(pin)
        write(actor, "staff", value.name) { dao.save(value.copy(name = value.name.trim(), normalizedName = Passwords.normalize(value.name), pinHash = hash)) }
    }
    suspend fun saveTable(actor: Actor, value: DiningTable): DiningTable {
        require(actor.role in setOf("admin", "mesero")) { "No puedes modificar mesas." }
        require(value.name.isNotBlank() && value.seats in 1..100)
        return write(actor, "table", value.name) {
            val id = dao.save(value.copy(name = value.name.trim()))
            value.copy(id = if (value.id == 0L) id else value.id)
        }
    }
    suspend fun createOrder(actor: Actor, items: JSONArray, table: String, note: String, waiterId: Long = 0,
        waiter: String = "", customerId: Long? = null, device: String = "", operationId: String? = null,
        requestHash: String = "", rawCustomer: JSONObject? = null): Comanda {
        require(actor.role in setOf("admin", "mesero", "cocina"))
        require(items.length() in 1..200) { "La comanda necesita de 1 a 200 partidas." }
        val clean = JSONArray()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            require(item.optString("name").isNotBlank()) { "Cada partida necesita nombre." }
            val rawQty = item.optString("qty", "1").toBigDecimalOrNull() ?: BigDecimal.ONE
            val qty = if (rawQty <= BigDecimal.ZERO) BigDecimal.ONE else rawQty
            require(qty <= BigDecimal("1000000")) { "Cantidad excesiva." }
            clean.put(JSONObject().put("product_id", item.optLong("product_id")).put("name", item.getString("name").take(200))
                .put("qty", qty.toDouble()).put("note", item.optString("note").take(2000)))
        }
        return write(actor, "new_comanda") {
            val key = operationId?.let { "comanda:${actor.id}:$it" }
            if (key != null) dao.receipt(key)?.let {
                require(it.requestHash == requestHash) { "Identificador de operación reutilizado con otros datos." }
                return@write requireNotNull(dao.comanda(it.response.toLong()))
            }
            val resolvedCustomer = if (rawCustomer != null && rawCustomer.optString("name").isNotBlank())
                registerCustomerInternal(Customer(name = rawCustomer.optString("name"), phone = rawCustomer.optString("phone")))
                else customerId?.takeIf { dao.customer(it) != null }
            val staff = dao.staff(waiterId)?.takeIf { it.active }
            val creatorId = if (actor.id > 0) actor.id else null
            val order = Comanda(waiter = staff?.name ?: waiter, waiterId = staff?.id ?: 0, tableName = table.take(200),
                note = note.take(4000), items = clean.toString(), device = device, customerId = resolvedCustomer,
                createdById = creatorId, createdByRole = if (creatorId != null) actor.role else "")
            val id = dao.save(order) // Capture INSERT id INSIDE transaction: never MAX(id).
            if (key != null) dao.save(OperationReceipt(key, requestHash, id.toString()))
            order.copy(id = id)
        }
    }
    suspend fun setStatus(actor: Actor, id: Long, status: String, expectedRevision: Long? = null): Comanda {
        require(status in STATUSES)
        require(actor.role in setOf("admin", "mesero", "cocina"))
        return write(actor, "comanda_status", "$id → $status") {
            val current = requireNotNull(dao.comanda(id)) { "No existe la comanda." }
            require(expectedRevision == null || current.revision == expectedRevision) { "Conflicto: la comanda cambió. Actualiza antes de reintentar." }
            val next = current.copy(status = status, updatedAt = now(), revision = current.revision + 1,
                kitchenId = if (actor.role == "cocina") actor.id else current.kitchenId,
                kitchenUser = if (actor.role == "cocina") actor.name else current.kitchenUser)
            dao.save(next); next
        }
    }
    suspend fun resetUserData(actor: Actor, id: Long, role: String): Int {
        actor.requireAdmin(); require(id > 0 && role in setOf("mesero", "cocina"))
        return write(actor, "reset_user_data", "$id/$role") {
            require(dao.staff(id)?.role == role) { "Usuario no registrado con ese rol." }; dao.deleteOwned(id)
        }
    }
    suspend fun saveSupplier(actor: Actor, supplier: Supplier) {
        actor.requireAdmin(); require(supplier.name.trim().length >= 2)
        require(supplier.email.isBlank() || android.util.Patterns.EMAIL_ADDRESS.matcher(supplier.email).matches()) { "Correo inválido." }
        write(actor, "supplier", supplier.name) {
            val previous = dao.allSupplier().find { it.id == supplier.id }
            dao.save(supplier.copy(name = supplier.name.trim()))
            if (previous != null && previous.name != supplier.name) dao.allIngredient().filter { it.supplier == previous.name }
                .forEach { dao.save(it.copy(supplier = supplier.name)) }
        }
    }
    suspend fun saveExpense(actor: Actor, expense: Expense) {
        actor.requireAdmin(); require(expense.concept.length >= 2 && expense.amount > 0 && expense.method in PAYMENT_METHODS)
        LocalDate.parse(expense.date)
        write(actor, "expense", expense.concept) { dao.save(expense) }
    }
    suspend fun suggestedPurchase(actor: Actor): Long {
        actor.requireAdmin()
        return write(actor, "purchase_suggested") {
            val ingredients = dao.allIngredient().filter { it.stock <= 0 || it.minimum > 0 && it.stock <= it.minimum }
            require(ingredients.isNotEmpty()) { "No hay insumos por reponer." }
            val id = dao.save(Purchase(note = "Reposición sugerida"))
            ingredients.forEach { ing ->
                val target = when { ing.ideal > 0 -> ing.ideal; ing.minimum > 0 -> ing.minimum * 2; else -> 1000 }
                val quantity = (target - ing.stock).coerceAtLeast(1000)
                dao.save(PurchaseItem(purchaseId = id, ingredientId = ing.id, name = ing.name, quantity = quantity, cost = ing.cost, supplier = ing.supplier))
            }; id
        }
    }
    suspend fun savePurchaseItem(actor: Actor, item: PurchaseItem) {
        actor.requireAdmin(); require(item.quantity > 0 && item.cost >= 0)
        write(actor, "purchase_item") { require(dao.purchase(item.purchaseId)?.status == "pendiente"); dao.save(item) }
    }
    suspend fun receivePurchase(actor: Actor, id: Long) {
        actor.requireAdmin()
        write(actor, "purchase_received", "$id") {
            val purchase = requireNotNull(dao.purchase(id)); require(purchase.status == "pendiente") { "La compra ya fue recibida." }
            val items = dao.purchaseItems(id).filter { it.checked }
            require(items.isNotEmpty()) { "Selecciona partidas para recibir." }
            items.forEach { movementInternal(actor, it.ingredientId, "entrada", it.quantity, "Compra #$id", it.cost) }
            dao.save(purchase.copy(status = "comprada"))
        }
    }
    suspend fun dismissAlert(actor: Actor, key: String, snapshot: String, snooze: Boolean) {
        actor.requireAdmin()
        write(actor, "alert_dismiss") { dao.save(AlertDismissal(key, snapshot, if (snooze) System.currentTimeMillis() + 3600000 else 0)) }
    }
}
