package com.restaurantpro.core

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate

class CommerceTest {
    @Test fun legacyCalculationVector() {
        val result = CheckoutMath.calculate(listOf(PricedLine(10000, 2000)), 2000, taxBasisPoints = 1600, tip = 1000)
        assertEquals(Totals(20000, 2000, 2880, 1000, 21880), result)
    }
    @Test fun percentDiscount() {
        assertEquals(10440L, CheckoutMath.calculate(listOf(PricedLine(10000, 1000)), 1000, true).total)
    }
    @Test fun fractionalQuantities() {
        assertEquals(150L, Decimal.line(100, 1500))
        assertEquals(1250L, Decimal.quantity("1,25"))
        assertEquals("1.25", Decimal.qty(1250))
    }
    @Test fun halfEvenExplicit() {
        assertEquals(100L, Decimal.money("1.005"))
        assertEquals(102L, Decimal.money("1.015"))
    }
    @Test(expected = IllegalArgumentException::class) fun emptyCart() { CheckoutMath.calculate(emptyList()) }
    @Test(expected = IllegalArgumentException::class) fun negativeQuantity() { CheckoutMath.calculate(listOf(PricedLine(100, -1))) }
    @Test(expected = IllegalArgumentException::class) fun excessiveDiscount() { CheckoutMath.calculate(listOf(PricedLine(100, 1000)), 101) }
    @Test(expected = NumberFormatException::class) fun nonFiniteMoney() { Decimal.money("NaN") }
    @Test fun fefoDatesThenUndated() {
        val lots = listOf(StockLot(1, 3000, null), StockLot(2, 2000, LocalDate.of(2030, 2, 1)), StockLot(3, 1000, LocalDate.of(2030, 1, 1)))
        assertEquals(listOf(Allocation(3, 1000), Allocation(2, 2000), Allocation(1, 500)), Fefo.allocate(lots, 3500))
    }
    @Test(expected = IllegalArgumentException::class) fun insufficientLots() { Fefo.allocate(emptyList(), 1) }
    @Test fun legacyNegativeStockExplicit() { assertEquals(listOf(Allocation(null, 1000)), Fefo.allocate(emptyList(), 1000, true)) }
    @Test fun framingOnlyFirstLine() {
        assertEquals("{}", WireLine.utf8(WireLine.read(ByteArrayInputStream("{}\nsecond\n".toByteArray()))))
    }
    @Test(expected = IllegalArgumentException::class) fun oversizedFrame() { WireLine.read(ByteArrayInputStream(ByteArray(WireLine.LIMIT) { 65 })) }
    @Test(expected = IllegalArgumentException::class) fun incompleteFrame() { WireLine.read(ByteArrayInputStream("{}".toByteArray())) }
    @Test(expected = java.nio.charset.CharacterCodingException::class) fun malformedUtf8() { WireLine.utf8(byteArrayOf(0xc0.toByte())) }
}
