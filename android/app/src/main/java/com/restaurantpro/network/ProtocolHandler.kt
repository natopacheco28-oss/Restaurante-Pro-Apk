package com.restaurantpro.network

import android.util.Base64
import com.restaurantpro.BuildConfig
import com.restaurantpro.core.WireLine
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class ProtocolHandler(private val repo: PosRepository, private val images: ImageStore) {
    private data class Session(val actor: Actor, val expires: Long)
    private val sessions = ConcurrentHashMap<String, Session>()
    private val devices = ConcurrentHashMap<String, Actor>()
    private val resetLimiter = LoginLimiter()
    fun revokeSessions() { sessions.clear(); devices.clear() }
    private fun ok() = JSONObject().put("ok", true)
    private fun error(message: String) = JSONObject().put("ok", false).put("message", message)
    private fun strictId(request: JSONObject, key: String): Long? {
        val value = request.opt(key)
        if (value is Boolean || value == null || value === JSONObject.NULL) return null
        return value.toString().toLongOrNull()?.takeIf { it >= 0 }
    }
    suspend fun handle(request: JSONObject, source: String): JSONObject {
        return try { bounded(dispatch(request, source)) }
        catch (e: Exception) { error(when (e) {
            is android.database.sqlite.SQLiteConstraintException -> "Datos duplicados o relacionados con otros registros."
            is IllegalArgumentException, is IllegalStateException -> e.message ?: "Datos inválidos."
            is org.json.JSONException -> "Petición JSON inválida."
            else -> "No se pudo completar la operación. Revisa la conexión y el estado del servidor."
        }) }
    }
    private suspend fun dispatch(r: JSONObject, source: String): JSONObject {
        val config = repo.dao.settings() ?: return error("Configura la tableta principal primero.")
        if (config.networkToken.isNotEmpty() && !java.security.MessageDigest.isEqual(config.networkToken.toByteArray(), r.optString("token").trim().toByteArray())) return error("PIN incorrecto.")
        val action = r.optString("action")
        val sessionless = setOf("ping", "login", "waiters", "register_device", "user_status", "reset_user_data")
        val declared = strictId(r, "user_id") ?: 0
        if (action !in sessionless && declared > 0 && repo.dao.staff(declared)?.active != true) {
            devices.remove(source)
            return error("Tu usuario fue eliminado o desactivado. Inicia sesión de nuevo.").put("session_revoked", true)
        }
        var actor: Actor? = null
        if (action !in sessionless) {
            val session = sessions[r.optString("session_token")]
            if (session != null && session.expires > android.os.SystemClock.elapsedRealtime()) {
                val user = repo.dao.staff(session.actor.id)
                if (user == null || !user.active || user.role != session.actor.role) return error("Sesión revocada.").put("session_revoked", true)
                actor = session.actor
            } else if (config.legacyEnabled) {
                val user = repo.dao.staff(declared)
                actor = if (user != null && user.active) Actor(user.id, user.name, user.role) else devices[source]
                if (actor == null) {
                    val named = r.optString("waiter")
                    val id = r.optLong("waiter_id")
                    val staff = repo.dao.staff(id)?.takeIf { it.active } ?: if (named.isNotBlank()) runCatching { repo.login(named, r.optString("pin"), "legacy:$source") }.getOrNull()?.let { repo.dao.staff(it.id) } else null
                    actor = staff?.let { Actor(it.id, it.name, it.role) } ?: Actor(0, named.ifBlank { "Dispositivo legado" }, if (r.optString("role") == "cocina") "cocina" else "mesero")
                }
            } else return error("Inicia sesión. Para APK antiguas activa explícitamente el modo compatible.").put("session_revoked", true)
        }
        when (action) {
            "ping" -> return ok().put("app", "Restaurante Pro").put("version", BuildConfig.VERSION_NAME).put("protocol", 2)
                .put("role", r.optString("role")).put("menu_version", menu().optString("menu_version"))
                .put("capabilities", JSONArray(listOf("session_token", "operation_id", "expected_revision")))
            "waiters" -> {
                val role = r.optString("role")
                return ok().put("waiters", JSONArray(repo.dao.allStaff().filter { it.active && (role !in setOf("mesero", "cocina") || it.role == role) }
                    .sortedBy { it.name.lowercase() }.map { JSONObject().put("id", it.id).put("name", it.name).put("role", it.role).put("needs_pin", it.pinHash.isNotBlank()) }))
            }
            "register_device" -> {
                val role = r.optString("role"); require(role in setOf("mesero", "cocina")) { "Rol inválido (usa «mesero» o «cocina»)." }
                val name = r.optString("waiter")
                if (role == "mesero" && name.isNotBlank()) {
                    val user = repo.login(name, r.optString("pin"), "register:$source")
                    require(user.role == "mesero") { "El usuario no es mesero." }; devices[source] = user
                    return ok().put("waiter", user.name).put("message", "Dispositivo registrado como mesero (${user.name}).")
                }
                return ok().put("message", "Dispositivo registrado como $role.")
            }
            "login" -> {
                val role = r.optString("role", "mesero").trim().lowercase()
                require(role in setOf("mesero", "cocina")) { "Rol inválido (usa «mesero» o «cocina»)." }
                val name = r.optString("user", r.optString("waiter"))
                val staff = repo.dao.allStaff().filter { it.active }
                if (staff.isEmpty() && config.legacyEnabled) {
                    val free = Actor(0, name.ifBlank { if (role == "cocina") "Cocina" else "Mesero" }, role)
                    devices[source] = free
                    return ok().put("free_mode", true).put("user", JSONObject().put("id", 0).put("name", free.name).put("role", role))
                        .put("protocol", 2).put("menu_version", menu().optString("menu_version"))
                }
                val user = repo.login(name, r.optString("pin"), "login:$source")
                require(user.role == role && user.id > 0) { "El usuario no está registrado con ese rol." }
                if (sessions.size > 2048) sessions.entries.removeIf { it.value.expires <= android.os.SystemClock.elapsedRealtime() }
                require(sessions.size <= 2048) { "Demasiadas sesiones. Reinicia el servidor de forma controlada." }
                val token = UUID.randomUUID().toString() + UUID.randomUUID().toString()
                sessions[token] = Session(user, android.os.SystemClock.elapsedRealtime() + 12 * 60 * 60 * 1000)
                devices[source] = user
                return ok().put("user", JSONObject().put("id", user.id).put("name", user.name).put("role", user.role))
                    .put("session_token", token).put("protocol", 2).put("menu_version", menu().optString("menu_version"))
            }
            "user_status" -> {
                val id = strictId(r, "user_id") ?: return error("user_id inválido.")
                val role = r.optString("role"); require(role in setOf("mesero", "cocina")) { "Rol inválido (usa «mesero» o «cocina»)." }
                val user = repo.dao.staff(id)
                val registered = if (id == 0L) repo.dao.allStaff().none { it.active } else user?.role == role
                return ok().put("user_id", id).put("role", role).put("registered", registered).put("active", registered && (id == 0L || user?.active == true))
            }
            "reset_user_data" -> {
                val id = strictId(r, "user_id") ?: return error("user_id inválido.")
                require(id > 0) { "El usuario genérico del modo libre (user_id 0) no se puede restablecer." }
                val role = r.optString("role"); require(role in setOf("mesero", "cocina")) { "Rol inválido (usa «mesero» o «cocina»)." }
                resetLimiter.check(source)
                if (!Passwords.verify(r.optString("developer_pin"), config.adminHash)) {
                    resetLimiter.failed(source); return error("PIN de desarrollador incorrecto.")
                }
                resetLimiter.success(source)
                val deleted = repo.resetUserData(Actor(0, config.adminName, "admin"), id, role)
                return ok().put("deleted", true).put("user_id", id).put("role", role).put("deleted_count", deleted).put("message", "Datos eliminados correctamente.")
            }
        }
        val user = requireNotNull(actor)
        when (action) {
            "menu" -> return fitMenu(menu())
            "sync" -> {
                val menu = menu()
                return if (r.optString("menu_version") == menu.getString("menu_version")) ok().put("changed", false).put("menu_version", menu.getString("menu_version"))
                else fitMenu(menu.put("changed", true))
            }
            "categories" -> return ok().put("categories", categories())
            "product_image" -> return image(r.optLong("product_id"), 512, true)
            "image" -> return image(r.optLong("product_id"), r.optInt("size", 256), false)
            "images" -> {
                val ids = r.optJSONArray("product_ids") ?: JSONArray()
                val output = ok().put("images", JSONArray()).put("missing", JSONArray()).put("deferred", JSONArray()).put("max_batch", 30)
                for (i in 0 until minOf(ids.length(), 30)) {
                    val id = ids.optString(i).toLongOrNull() ?: continue
                    val image = image(id, r.optInt("size", 256), false)
                    if (!image.getBoolean("ok")) output.getJSONArray("missing").put(id) else {
                        val list = output.getJSONArray("images"); list.put(image)
                        if (size(output) > WireLine.LIMIT - 2048) { list.remove(list.length() - 1); output.getJSONArray("deferred").put(id) }
                    }
                }; return output
            }
            "tables" -> return ok().put("tables", JSONArray(repo.dao.allDiningTable().filter { it.active }.sortedBy { it.name.lowercase() }.map(::tableJson)))
            "add_table", "set_table" -> {
                val current = if (action == "set_table") repo.dao.allDiningTable().find { it.id == r.optLong("id") } ?: kotlin.error("La mesa no existe.") else null
                val table = DiningTable(id = current?.id ?: 0, name = r.optString("name").ifBlank { current?.name ?: "" },
                    seats = r.optInt("seats", current?.seats ?: 4).coerceAtLeast(1), active = if (r.has("active")) r.optBoolean("active", true) else current?.active ?: true,
                    createdAt = current?.createdAt ?: now())
                return ok().put("table", tableJson(repo.saveTable(requireNotNull(user), table)))
            }
            "customers" -> {
                val search = r.optString("search").lowercase()
                val list = repo.dao.allCustomer().filter { it.active && (it.name.lowercase().contains(search) || it.phone.contains(search)) }.sortedBy { it.name.lowercase() }.take(300)
                val result = ok().put("customers", JSONArray(list.map { JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone).put("points", it.points) }))
                while (size(result) > WireLine.LIMIT) { result.getJSONArray("customers").remove(result.getJSONArray("customers").length() - 1); result.put("truncated", true) }
                return result
            }
            "new_comanda" -> {
                val op = r.optString("operation_id").takeIf { it.isNotBlank() }; require(op == null || op.length in 8..100)
                val order = repo.createOrder(requireNotNull(user), r.optJSONArray("items") ?: JSONArray(), r.optString("table"), r.optString("note"),
                    r.optLong("waiter_id", if (user.role == "mesero") user.id else 0), r.optString("waiter", user.name),
                    strictId(r, "customer_id")?.takeIf { it > 0 }, source, op, Passwords.digest(canonical(r)), r.optJSONObject("customer"))
                val response = ok().put("id", order.id).put("folio", order.id).put("message", "Comanda #${order.id} recibida en cocina.")
                order.customerId?.let { repo.dao.customer(it) }?.let { response.put("customer", JSONObject().put("id", it.id).put("name", it.name).put("points", it.points)) }
                return response
            }
            "comandas" -> {
                val since = r.optLong("since_id").coerceAtLeast(0); val exclude = r.optBoolean("exclude_delivered")
                val status = r.optString("status"); require(status.isBlank() || status in STATUSES)
                var orders = repo.dao.allComanda().filter { it.id > since && (!exclude || it.status in STATUSES.take(3)) && (status.isBlank() || it.status == status) }.sortedBy { it.id }
                val full = since == 0L && exclude
                if (!full) orders = orders.take(80)
                val response = ok().put("comandas", JSONArray(orders.map { orderJson(it) })).put("menu_version", menu().optString("menu_version"))
                if (full) response.put("full", true).put("count", orders.size)
                val optional = listOf("items_text", "device", "customer_phone", "customer_points", "kitchen_user", "kitchen_id", "created_by_role", "created_by_id", "customer_id", "updated_at")
                for (field in optional) { if (size(response) <= WireLine.LIMIT) break
                    response.put("compact", true); val array = response.getJSONArray("comandas"); for (i in 0 until array.length()) array.getJSONObject(i).remove(field) }
                return if (size(response) > WireLine.LIMIT) error("Hay demasiadas comandas activas para una sola respuesta (límite 64 KiB).") else response
            }
            "set_status" -> {
                val order = repo.setStatus(requireNotNull(user), r.optLong("id"), r.optString("status"), if (r.has("expected_revision")) strictId(r, "expected_revision") else null)
                return ok().put("folio", order.id).put("status", order.status).put("revision", order.revision)
            }
            else -> return error("Acción desconocida: ${action.ifBlank { "(vacía)" }}")
        }
    }
    private suspend fun categories() = JSONArray(repo.dao.allCategory().sortedWith(compareBy<Category> { it.sort }.thenBy { it.name.lowercase() })
        .map { JSONObject().put("id", it.id).put("name", it.name).put("sort", it.sort) })
    private suspend fun menu(): JSONObject {
        val categories = repo.dao.allCategory().associateBy { it.id }
        val products = JSONArray(repo.dao.allProduct().filter { it.available }.sortedBy { it.name.lowercase() }.map { p ->
            val available = images.available(p.image)
            JSONObject().put("id", p.id).put("name", p.name).put("price", p.price / 100.0).put("category", categories[p.categoryId]?.name ?: "")
                .put("category_id", p.categoryId ?: 0).put("image_available", available).put("image_id", if (available) p.image.take(16) else "")
        })
        val result = ok().put("products", products).put("categories", categories()).put("count", products.length())
        return result.put("menu_version", Passwords.digest(result.toString()).take(16))
    }
    private fun fitMenu(response: JSONObject): JSONObject {
        if (size(response) <= WireLine.LIMIT) return response
        response.remove("categories"); response.put("compact", true)
        for (field in listOf("image_id", "category_id")) {
            if (size(response) <= WireLine.LIMIT) break
            val products = response.getJSONArray("products"); for (i in 0 until products.length()) products.getJSONObject(i).remove(field)
        }
        return if (size(response) <= WireLine.LIMIT) response else error("El menú es demasiado grande para enviarlo a la APK (límite 64 KiB).")
    }
    private suspend fun image(id: Long, side: Int, legacy: Boolean): JSONObject {
        val product = repo.dao.product(id) ?: return error("Imagen no disponible.")
        val bytes = images.thumbnail(product.image, side) ?: return error("Imagen no disponible.")
        val result = ok().put("product_id", id)
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return if (legacy) result.put("image_base64", encoded) else result.put("image_id", product.image.take(16)).put("mime", "image/jpeg").put("size", side.coerceIn(64, 512)).put("data", encoded)
    }
    private fun tableJson(t: DiningTable) = JSONObject().put("id", t.id).put("name", t.name).put("seats", t.seats).put("active", if (t.active) 1 else 0).put("created_at", t.createdAt)
    private suspend fun orderJson(c: Comanda): JSONObject {
        val items = JSONArray(c.items); val customer = c.customerId?.let { repo.dao.customer(it) }
        return JSONObject().put("id", c.id).put("folio", c.id).put("waiter", c.waiter).put("waiter_id", c.waiterId)
            .put("table_name", c.tableName).put("note", c.note).put("items", items).put("status", c.status)
            .put("status_label", STATUS_LABELS[STATUSES.indexOf(c.status).coerceAtLeast(0)]).put("device", c.device)
            .put("created_at", c.createdAt).put("updated_at", c.updatedAt).put("customer_id", c.customerId ?: 0)
            .put("customer_name", customer?.name ?: "").put("customer_phone", customer?.phone ?: "").put("customer_points", customer?.points ?: 0)
            .put("kitchen_id", c.kitchenId).put("kitchen_user", c.kitchenUser).put("created_by_id", c.createdById ?: 0)
            .put("created_by_role", c.createdByRole).put("revision", c.revision)
            .put("items_text", (0 until items.length()).joinToString("\n") { i -> items.getJSONObject(i).let { "${it.opt("qty")} × ${it.optString("name")}" } })
    }
    private fun size(json: JSONObject) = json.toString().toByteArray(Charsets.UTF_8).size + 1
    private fun bounded(json: JSONObject): JSONObject = if (size(json) <= WireLine.LIMIT) json else error("La respuesta supera el límite de 64 KiB. Reduce los resultados.")
    private fun canonical(value: Any?): String = when (value) {
        is JSONObject -> value.keys().asSequence().filter { it !in setOf("token", "session_token") }.sorted().joinToString(",", "{", "}") { JSONObject.quote(it) + ":" + canonical(value.opt(it)) }
        is JSONArray -> (0 until value.length()).joinToString(",", "[", "]") { canonical(value.opt(it)) }
        null, JSONObject.NULL -> "null"
        is String -> JSONObject.quote(value)
        else -> value.toString()
    }
}
