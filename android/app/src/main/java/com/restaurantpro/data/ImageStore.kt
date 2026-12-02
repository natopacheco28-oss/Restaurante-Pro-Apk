package com.restaurantpro.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.restaurantpro.domain.Passwords
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

class ImageStore(private val context: Context) {
    val directory = File(context.filesDir, "images").apply { mkdirs() }
    private val cache = File(context.cacheDir, "thumbs").apply { mkdirs() }
    private val failed = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    fun file(name: String): File? = name.takeIf { it.matches(Regex("[a-f0-9]{64}\\.img")) }
        ?.let { File(directory, it).takeIf(File::isFile) }
    fun available(name: String): Boolean = name !in failed && file(name)?.let { valid(it) } == true
    private fun valid(file: File): Boolean {
        if (file.length() > 40L * 1024 * 1024) return false
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        return options.outWidth > 0 && options.outHeight > 0 && options.outWidth.toLong() * options.outHeight <= 60000000
    }
    fun import(uri: Uri): String {
        val tmp = File.createTempFile("photo-", ".tmp", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)!!.use { input -> tmp.outputStream().use { out ->
                val buffer = ByteArray(8192); var count = 0L
                while (true) { val n = input.read(buffer); if (n < 0) break; count += n
                    require(count <= 40L * 1024 * 1024) { "La imagen supera 40 MiB." }; out.write(buffer, 0, n) }
            } }
            require(valid(tmp)) { "Imagen inválida o mayor a 60 megapíxeles." }
            val digest = MessageDigest.getInstance("SHA-256")
            tmp.inputStream().use { input -> val buf = ByteArray(8192); while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) } }
            val name = digest.digest().joinToString("") { "%02x".format(it) } + ".img"
            val dest = File(directory, name)
            if (!dest.exists()) tmp.copyTo(dest)
            return name
        } finally { tmp.delete() }
    }
    @Synchronized fun thumbnail(name: String, requested: Int = 512): ByteArray? {
        val side = requested.coerceIn(64, 512)
        val source = file(name) ?: return null
        val target = File(cache, "${name}_$side.jpg")
        if (target.exists()) return target.readBytes().takeIf { Base64.encodeToString(it, Base64.NO_WRAP).length <= 56000 }
        if (!available(name)) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= side) sample *= 2
            val bitmap = requireNotNull(BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample }))
            try {
                val sizes = (listOf(side) + listOf(512,448,384,320,256,224,192,160,128,96,64).filter { it < side }).distinct()
                for (size in sizes) {
                    val ratio = minOf(1.0, size.toDouble() / maxOf(bitmap.width, bitmap.height))
                    val resized = Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
                    val white = Bitmap.createBitmap(resized.width, resized.height, Bitmap.Config.ARGB_8888)
                    Canvas(white).apply { drawColor(Color.WHITE); drawBitmap(resized, 0f, 0f, null) }
                    try {
                        for (quality in listOf(82,72,62,52,42)) {
                            val output = ByteArrayOutputStream(); white.compress(Bitmap.CompressFormat.JPEG, quality, output)
                            val data = output.toByteArray()
                            if (4 * ((data.size + 2) / 3) <= 56000) { target.writeBytes(data); return data }
                        }
                    } finally { white.recycle(); if (resized !== bitmap) resized.recycle() }
                }
                null
            } finally { bitmap.recycle() }
        }.getOrElse { failed.add(name); null }
    }
}
