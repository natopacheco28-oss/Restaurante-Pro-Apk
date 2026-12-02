package com.restaurantpro.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** Money is integer minor units; quantities are thousandths. Never persist Double. */
object Decimal {
    fun money(text: String): Long = scaled(text, 2)
    fun quantity(text: String): Long = scaled(text, 3)
    private fun scaled(text: String, scale: Int): Long =
        text.trim().replace(",", ".").toBigDecimal().setScale(scale, RoundingMode.HALF_EVEN)
            .movePointRight(scale).longValueExact()
    fun display(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()
    fun qty(milli: Long): String = BigDecimal.valueOf(milli, 3).stripTrailingZeros().toPlainString()
    fun line(price: Long, quantity: Long): Long = BigDecimal.valueOf(price)
        .multiply(BigDecimal.valueOf(quantity, 3)).setScale(0, RoundingMode.HALF_EVEN).longValueExact()
}

data class PricedLine(val price: Long, val quantity: Long)
data class Totals(val subtotal: Long, val discount: Long, val tax: Long, val tip: Long, val total: Long)
object CheckoutMath {
    fun calculate(lines: List<PricedLine>, discount: Long = 0, percentDiscount: Boolean = false,
                  taxBasisPoints: Int = 1600, tip: Long = 0): Totals {
        require(lines.isNotEmpty()) { "El carrito está vacío." }
        require(lines.all { it.price >= 0 && it.quantity > 0 }) { "Precio o cantidad inválidos." }
        require(discount >= 0 && tip >= 0 && taxBasisPoints in 0..10000) { "Importes o impuesto inválidos." }
        val subtotal = lines.fold(BigDecimal.ZERO) { sum, line ->
            sum + BigDecimal.valueOf(line.price) * BigDecimal.valueOf(line.quantity, 3)
        }.setScale(0, RoundingMode.HALF_EVEN).longValueExact()
        val actualDiscount = if (percentDiscount) {
            require(discount <= 10000) { "El descuento supera 100%." }
            BigDecimal.valueOf(subtotal).multiply(BigDecimal.valueOf(discount, 4))
                .setScale(0, RoundingMode.HALF_EVEN).longValueExact()
        } else discount
        require(actualDiscount <= subtotal) { "El descuento supera el subtotal." }
        val taxable = subtotal - actualDiscount
        val tax = BigDecimal.valueOf(taxable).multiply(BigDecimal.valueOf(taxBasisPoints.toLong(), 4))
            .setScale(0, RoundingMode.HALF_EVEN).longValueExact()
        return Totals(subtotal, actualDiscount, tax, tip, Math.addExact(Math.addExact(taxable, tax), tip))
    }
}

data class StockLot(val id: Long, val quantity: Long, val expiration: LocalDate?)
data class Allocation(val lotId: Long?, val quantity: Long)
object Fefo {
    fun allocate(lots: List<StockLot>, quantity: Long, allowUnallocated: Boolean = false): List<Allocation> {
        require(quantity > 0) { "La cantidad debe ser mayor a cero." }
        var remaining = quantity
        val allocations = mutableListOf<Allocation>()
        lots.filter { it.quantity > 0 }.sortedWith(compareBy<StockLot> { it.expiration == null }
            .thenBy { it.expiration }.thenBy { it.id }).forEach { lot ->
            val taken = minOf(remaining, lot.quantity)
            if (taken > 0) allocations += Allocation(lot.id, taken)
            remaining -= taken
        }
        require(remaining == 0L || allowUnallocated) { "Existencias insuficientes en lotes." }
        if (remaining > 0) allocations += Allocation(null, remaining)
        return allocations
    }
}

/** Exact byte limit checked while reading, not after unbounded allocation. */
object WireLine {
    const val LIMIT = 65536
    fun read(input: java.io.InputStream): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        while (true) {
            val byte = input.read()
            require(byte != -1) { "Petición incompleta: falta salto de línea." }
            if (byte == 10) return output.toByteArray()
            require(output.size() < LIMIT - 1) { "Mensaje demasiado grande." }
            output.write(byte)
        }
    }
    fun utf8(bytes: ByteArray): String = Charsets.UTF_8.newDecoder()
        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
}
