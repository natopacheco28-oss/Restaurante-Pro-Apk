package com.restaurantpro.printing

import android.Manifest
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.*
import android.graphics.BitmapFactory
import androidx.core.content.ContextCompat
import com.restaurantpro.core.Decimal
import com.restaurantpro.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

object TicketRenderer {
    fun render(sale: Sale, items: List<SaleItem>, settings: BusinessSettings): String {
        val snapshot = JSONObject(sale.ticketSettings.ifBlank { "{}" })
        val width = settings.paperWidth
        val currency = snapshot.optString("currency", settings.currency)
        fun money(v: Long) = currency + Decimal.display(v)
        val lines = mutableListOf<String>()
        fun wrap(text: String) { text.split('\n').forEach { paragraph ->
            var remaining = paragraph
            while (remaining.length > width) {
                val end = remaining.lastIndexOf(' ', width).takeIf { it > 0 } ?: width
                lines += remaining.take(end); remaining = remaining.drop(end).trimStart()
            }; lines += remaining
        } }
        fun pair(label: String, amount: String) {
            if (label.length + amount.length + 1 > width) { wrap(label); lines += amount.padStart(width) }
            else lines += label + " ".repeat(width - label.length - amount.length) + amount
        }
        wrap(snapshot.optString("name", settings.name).uppercase())
        snapshot.optString("phone", settings.phone).takeIf { it.isNotBlank() }?.let { wrap("Tel: $it") }
        lines += "=".repeat(width)
        wrap("Folio: #${sale.id.toString().padStart(6, '0')}"); wrap("Fecha: ${sale.createdAt}")
        wrap("Pedido: ${sale.orderType}"); if (sale.tableName.isNotBlank()) wrap("Mesa: ${sale.tableName}")
        if (sale.waiter.isNotBlank()) wrap("Mesero: ${sale.waiter}")
        if (sale.customerName.isNotBlank()) wrap("Cliente: ${sale.customerName}")
        lines += "-".repeat(width)
        items.forEach { item -> pair("${Decimal.qty(item.quantity)} x ${item.name}", money(Decimal.line(item.price, item.quantity)))
            if (item.note.isNotBlank()) wrap("  > ${item.note}") }
        lines += "-".repeat(width)
        pair("Subtotal", money(sale.subtotal)); if (sale.discount > 0) pair("Descuento", "-${money(sale.discount)}")
        if (sale.taxBasisPoints > 0) pair("Impuesto (${sale.taxBasisPoints / 100.0}%)", money(sale.tax))
        if (sale.tip > 0) pair("Propina", money(sale.tip))
        pair("TOTAL", money(sale.total)); pair("Pago (${sale.method})", money(sale.paid))
        if (sale.method == "efectivo") pair("Cambio", money(sale.change))
        if (sale.pointsEarned > 0 || sale.pointsBalance > 0) {
            pair("Puntos ganados", "+${sale.pointsEarned}"); pair("Balance de puntos", "${sale.pointsBalance}")
            pair("Valor de puntos", money(sale.pointsBalance * snapshot.optLong("point_value", settings.pointValue)))
        }
        lines += "=".repeat(width); wrap(snapshot.optString("footer", settings.footer))
        return lines.joinToString("\n")
    }
    fun bytes(text: String, cut: Boolean, drawer: Boolean, logo: ByteArray? = null): ByteArray = ByteArrayOutputStream().apply {
        write(byteArrayOf(27, 64)); write(byteArrayOf(27, 116, 0)) // CP437
        if (logo != null) { write(byteArrayOf(27, 97, 1)); write(logo); write(byteArrayOf(27, 97, 0)) }
        write(text.toByteArray(charset("IBM437"))); write(byteArrayOf(10,10,10))
        if (drawer) write(byteArrayOf(27,112,0,25,(-6).toByte()))
        if (cut) write(byteArrayOf(29,86,66,0))
    }.toByteArray()
    fun raster(image: ByteArray): ByteArray {
        val source = requireNotNull(BitmapFactory.decodeByteArray(image, 0, image.size))
        val scaled = android.graphics.Bitmap.createScaledBitmap(source, 128, (source.height * 128.0 / source.width).toInt().coerceIn(1,256), true)
        try {
            val rowBytes = (scaled.width + 7) / 8
            val data = ByteArray(rowBytes * scaled.height)
            for (y in 0 until scaled.height) for (x in 0 until scaled.width) {
                val color = scaled.getPixel(x,y)
                val darkness = (android.graphics.Color.red(color) * 299 + android.graphics.Color.green(color) * 587 + android.graphics.Color.blue(color) * 114) / 1000
                if (darkness < 128) { val index = y * rowBytes + x / 8; data[index] = (data[index].toInt() or (128 shr (x % 8))).toByte() }
            }
            return byteArrayOf(29,118,48,0, (rowBytes % 256).toByte(), (rowBytes / 256).toByte(), (scaled.height % 256).toByte(), (scaled.height / 256).toByte()) + data
        } finally { if (scaled !== source) scaled.recycle(); source.recycle() }
    }
}

class ThermalPrinter(private val context: Context, private val images: ImageStore) {
    @Suppress("MissingPermission")
    fun bluetoothDevices(): List<Pair<String, String>> {
        if (android.os.Build.VERSION.SDK_INT >= 31 && ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return emptyList()
        return context.getSystemService(BluetoothManager::class.java).adapter?.bondedDevices.orEmpty().map { (it.name ?: "Impresora Bluetooth") to it.address }
    }
    fun usbDevices(): List<Pair<String, String>> = context.getSystemService(UsbManager::class.java).deviceList.values
        .filter { device -> (0 until device.interfaceCount).any { device.getInterface(it).interfaceClass == 7 } }
        .map { (it.productName ?: "USB ${it.vendorId}:${it.productId}") to it.deviceName }
    fun requestUsb(address: String) {
        val manager = context.getSystemService(UsbManager::class.java)
        val device = manager.deviceList[address] ?: error("Selecciona una impresora USB conectada.")
        val permission = PendingIntent.getBroadcast(context, 1, Intent("com.restaurantpro.USB_PERMISSION").setPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)
        manager.requestPermission(device, permission)
    }
    @Suppress("MissingPermission")
    suspend fun print(text: String, settings: BusinessSettings) = withContext(Dispatchers.IO) {
        val logo = images.thumbnail(settings.logo, 128)?.let { TicketRenderer.raster(it) }
        val bytes = TicketRenderer.bytes(text, settings.autoCut, settings.openDrawer, logo)
        when (settings.printerType) {
            "tcp" -> {
                require(settings.printerHost.isNotBlank()) { "Configura la IP de la impresora." }
                Socket().use { socket -> socket.connect(InetSocketAddress(settings.printerHost, settings.printerPort), 5000)
                    socket.soTimeout = 5000; socket.getOutputStream().write(bytes); socket.getOutputStream().flush() }
            }
            "bluetooth" -> {
                require(android.os.Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) { "Autoriza Bluetooth desde la configuración de impresora." }
                val adapter = requireNotNull(context.getSystemService(BluetoothManager::class.java).adapter) { "Bluetooth no disponible." }
                require(adapter.isEnabled) { "Enciende Bluetooth y empareja la impresora en Android." }
                val device = adapter.getRemoteDevice(settings.printerAddress)
                device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")).use { socket ->
                    val timer = java.util.Timer(true)
                    timer.schedule(object : java.util.TimerTask() { override fun run() { runCatching { socket.close() } } }, 10000)
                    try { socket.connect(); socket.outputStream.write(bytes); socket.outputStream.flush() } finally { timer.cancel() }
                }
            }
            "usb" -> {
                val manager = context.getSystemService(UsbManager::class.java)
                val device = manager.deviceList[settings.printerAddress] ?: error("Impresora USB desconectada.")
                require(manager.hasPermission(device)) { "Autoriza el acceso USB y vuelve a imprimir." }
                val intf = (0 until device.interfaceCount).map { device.getInterface(it) }.first { it.interfaceClass == 7 }
                val endpoint = (0 until intf.endpointCount).map { intf.getEndpoint(it) }.first { it.direction == UsbConstants.USB_DIR_OUT && it.type == UsbConstants.USB_ENDPOINT_XFER_BULK }
                val connection = requireNotNull(manager.openDevice(device)) { "No se pudo abrir la impresora USB." }
                try {
                    require(connection.claimInterface(intf, true)) { "Impresora USB ocupada." }
                    var offset = 0
                    while (offset < bytes.size) { val chunk = bytes.copyOfRange(offset, minOf(bytes.size, offset + 4096))
                        val count = connection.bulkTransfer(endpoint, chunk, chunk.size, 5000); require(count > 0) { "No se confirmó la transferencia USB." }; offset += count }
                } finally { connection.releaseInterface(intf); connection.close() }
            }
            else -> error("Transporte de impresora no reconocido.")
        }
    }
}
