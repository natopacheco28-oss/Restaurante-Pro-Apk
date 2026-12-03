package com.restaurantpro.backup

import android.content.ContentValues
import android.content.Context
import androidx.room.withTransaction
import com.restaurantpro.data.*
import com.restaurantpro.domain.*
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/** Logical snapshot in a Room read transaction: includes committed WAL, settings and media. */
class BackupManager(private val context: Context, private val repo: PosRepository, private val images: ImageStore) {
    private val magic = "RPROENC1".toByteArray()
    val directory = File(context.filesDir, "backups").apply { mkdirs() }
    suspend fun snapshot(): ByteArray = repo.maintenanceGate.withLock {
        repo.db.withTransaction {
            val payload = JSONObject().put("format", 1).put("database_version", 1).put("created_at", now())
            val database = repo.db.openHelper.readableDatabase
            val tables = JSONObject()
            PosDatabase.TABLES.forEach { table ->
                val rows = JSONArray()
                database.query("SELECT * FROM `$table`").use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = JSONObject()
                        cursor.columnNames.forEachIndexed { index, name -> row.put(name, when (cursor.getType(index)) {
                            android.database.Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                            android.database.Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                            android.database.Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                            else -> cursor.getString(index)
                        }) }; rows.put(row)
                    }
                }; tables.put(table, rows)
            }
            payload.put("tables", tables)
            val sequences = JSONObject()
            database.query("SELECT name,seq FROM sqlite_sequence").use { while(it.moveToNext()) sequences.put(it.getString(0), it.getLong(1)) }
            payload.put("sequences", sequences)
            val files = linkedMapOf("database.json" to payload.toString().toByteArray())
            val referenced = repo.dao.allProduct().map { it.image } + listOfNotNull(repo.dao.settings()?.logo)
            referenced.distinct().filter { it.isNotBlank() }.forEach { name ->
                val file = requireNotNull(images.file(name)) { "Falta una imagen referenciada: $name" }
                files["images/$name"] = file.readBytes()
            }
            require(files.values.sumOf { it.size.toLong() } <= 64L * 1024 * 1024) { "El respaldo supera 64 MiB. Divide/reduce las imágenes antes de exportar." }
            val checks = JSONObject(); files.forEach { (name, bytes) -> checks.put(name, digest(bytes)) }
            val buffer = ByteArrayOutputStream()
            ZipOutputStream(buffer).use { zip ->
                (files + ("manifest.json" to checks.toString().toByteArray())).forEach { (name, bytes) ->
                    zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry()
                }
            }; buffer.toByteArray()
        }
    }
    suspend fun automatic(): File {
        val bytes = snapshot()
        val dest = File(directory, "auto-${System.currentTimeMillis()}.rprozip")
        val temp = File(directory, "${dest.name}.tmp"); temp.writeBytes(bytes)
        check(temp.renameTo(dest)) { "No se pudo guardar el respaldo automático." }
        directory.listFiles()?.filter { it.extension == "rprozip" }?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }
        return dest
    }
    suspend fun export(actor: Actor, password: String): ByteArray {
        actor.requireAdmin(); require(password.length >= 8) { "El respaldo requiere una clave de al menos 8 caracteres." }
        val plain = snapshot()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        cipher.updateAAD(magic)
        return magic + salt + iv + cipher.doFinal(plain)
    }
    suspend fun restore(actor: Actor, bytes: ByteArray, password: String) {
        actor.requireAdmin()
        require(bytes.size in 53..(68 * 1024 * 1024)) { "Archivo de respaldo demasiado grande o incompleto." }
        require(bytes.copyOfRange(0, 8).contentEquals(magic)) { "Formato de respaldo no reconocido." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(password, bytes.copyOfRange(8, 24)), GCMParameterSpec(128, bytes.copyOfRange(24, 36)))
        cipher.updateAAD(magic)
        val plain = try { cipher.doFinal(bytes.copyOfRange(36, bytes.size)) } catch (_: Exception) { error("Clave incorrecta o respaldo alterado.") }
        restorePlain(actor, plain)
    }
    suspend fun restoreAutomatic(actor: Actor, name: String) {
        actor.requireAdmin()
        val file = directory.listFiles()?.find { it.name == name && it.extension == "rprozip" } ?: error("Respaldo no encontrado.")
        restorePlain(actor, file.readBytes())
    }
    private suspend fun restorePlain(actor: Actor, plain: ByteArray) {
        val files = linkedMapOf<String, ByteArray>(); var total = 0L
        ZipInputStream(ByteArrayInputStream(plain)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(files.size < 5000 && !entry.isDirectory && !files.containsKey(entry.name)) { "Archivo ZIP inválido." }
                require(entry.name in setOf("manifest.json", "database.json") || entry.name.matches(Regex("images/[a-f0-9]{64}\\.img"))) { "Ruta no permitida en respaldo." }
                val output = ByteArrayOutputStream(); val buf = ByteArray(8192)
                while (true) { val count = zip.read(buf); if (count < 0) break; total += count
                    require(total <= 64L * 1024 * 1024) { "Contenido del respaldo demasiado grande." }; output.write(buf, 0, count) }
                files[entry.name] = output.toByteArray()
            }
        }
        val manifest = JSONObject(String(requireNotNull(files["manifest.json"])))
        require(manifest.keys().asSequence().toSet() == files.keys - "manifest.json") { "Manifiesto incompleto." }
        manifest.keys().forEach { name -> require(digest(files.getValue(name)) == manifest.getString(name)) { "Integridad incorrecta: $name" } }
        val payload = JSONObject(String(requireNotNull(files["database.json"])))
        require(payload.getInt("format") == 1 && payload.getInt("database_version") == 1) { "Versión de respaldo no compatible." }
        val tables = payload.getJSONObject("tables")
        require(tables.keys().asSequence().toSet() == PosDatabase.TABLES.toSet()) { "Tablas incompletas." }
        val settings = tables.getJSONArray("settings"); require(settings.length() == 1)
        require(settings.getJSONObject(0).optString("adminHash").contains(':')) { "Credenciales de respaldo inválidas." }
        listOf("products" to "price", "lots" to "quantity", "customers" to "points", "sale_items" to "quantity").forEach { (table, field) ->
            val rows = tables.getJSONArray(table); for (i in 0 until rows.length()) require(rows.getJSONObject(i).getLong(field) >= 0) { "Valores inválidos en $table" }
        }
        val products = tables.getJSONArray("products")
        for (i in 0 until products.length()) { val name = products.getJSONObject(i).optString("image"); require(name.isBlank() || files.containsKey("images/$name")) { "Faltan imágenes del catálogo." } }
        automatic() // durable pre-restore copy; failure aborts import
        repo.maintenanceGate.withLock {
            // Media are content-addressed, copied before commit. On rollback, only harmless orphan files may remain.
            files.filterKeys { it.startsWith("images/") }.forEach { (path, data) ->
                require(path.substringAfter('/').substringBefore('.') == digest(data)) { "Nombre de imagen inconsistente." }
                val file = File(images.directory, path.substringAfter('/'))
                if (!file.exists()) file.writeBytes(data)
            }
            repo.db.withTransaction {
                val database = repo.db.openHelper.writableDatabase
                val sequences = mutableMapOf<String, Long>()
                database.query("SELECT name,seq FROM sqlite_sequence").use { while (it.moveToNext()) sequences[it.getString(0)] = it.getLong(1) }
                database.execSQL("PRAGMA defer_foreign_keys=ON")
                PosDatabase.TABLES.asReversed().forEach { database.execSQL("DELETE FROM `$it`") }
                PosDatabase.TABLES.forEach { table ->
                    val columns = mutableSetOf<String>()
                    database.query("PRAGMA table_info(`$table`)").use { while(it.moveToNext()) columns.add(it.getString(it.getColumnIndexOrThrow("name"))) }
                    val rows = tables.getJSONArray(table)
                    for (i in 0 until rows.length()) {
                        val row = rows.getJSONObject(i)
                        require(row.keys().asSequence().toSet() == columns) { "Columnas incompatibles en $table." }
                        val values = ContentValues()
                        row.keys().forEach { column -> when (val v = row.get(column)) {
                            JSONObject.NULL -> values.putNull(column)
                            is Number -> values.put(column, v.toLong())
                            else -> values.put(column, v.toString())
                        } }
                        database.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, values)
                    }
                }
                val prior = payload.getJSONObject("sequences")
                prior.keys().forEach { name -> require(name in PosDatabase.TABLES); sequences[name] = maxOf(sequences[name] ?: 0, prior.getLong(name)) }
                sequences.forEach { (name, seq) -> database.execSQL("UPDATE sqlite_sequence SET seq=MAX(seq,?) WHERE name=?", arrayOf(seq, name)) }
                database.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) { "Relaciones inválidas en respaldo." } }
                database.query("PRAGMA integrity_check").use { require(it.moveToFirst() && it.getString(0) == "ok") { "Base de datos dañada." } }
                repo.dao.save(AuditEntry(action = "restore", actor = actor.name, detail = "Restauración verificada; renovar sesiones"))
            }
        }
    }
    private fun digest(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    private fun key(password: String, salt: ByteArray): javax.crypto.SecretKey {
        val spec = PBEKeySpec(password.toCharArray(), salt, 200000, 256)
        return try { javax.crypto.spec.SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES") } finally { spec.clearPassword() }
    }
}
