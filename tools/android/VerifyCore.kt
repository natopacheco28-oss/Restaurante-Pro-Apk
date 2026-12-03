import com.restaurantpro.core.*
import java.io.ByteArrayInputStream
import java.time.LocalDate

fun main() {
    var passed = 0
    fun verify(condition: Boolean) { check(condition); passed++ }
    verify(CheckoutMath.calculate(listOf(PricedLine(10000,2000)),2000,taxBasisPoints=1600,tip=1000)==Totals(20000,2000,2880,1000,21880))
    verify(CheckoutMath.calculate(listOf(PricedLine(10000,1000)),1000,true).total==10440L)
    verify(Decimal.quantity("1,25")==1250L)
    verify(Decimal.line(100,1500)==150L)
    verify(Decimal.money("1.005")==100L && Decimal.money("1.015")==102L)
    verify(runCatching { Decimal.money("NaN") }.isFailure)
    verify(runCatching { CheckoutMath.calculate(emptyList()) }.isFailure)
    verify(runCatching { CheckoutMath.calculate(listOf(PricedLine(100,-1))) }.isFailure)
    verify(runCatching { CheckoutMath.calculate(listOf(PricedLine(100,1000)),101) }.isFailure)
    verify(Fefo.allocate(listOf(StockLot(1,3000,null), StockLot(2,2000,LocalDate.of(2030,1,1))),2500)==listOf(Allocation(2,2000),Allocation(1,500)))
    verify(runCatching { Fefo.allocate(emptyList(),1) }.isFailure)
    verify(WireLine.utf8(WireLine.read(ByteArrayInputStream("{}\nsecond\n".toByteArray())))=="{}")
    verify(runCatching { WireLine.read(ByteArrayInputStream("{}".toByteArray())) }.isFailure)
    verify(runCatching { WireLine.read(ByteArrayInputStream(ByteArray(WireLine.LIMIT) {65})) }.isFailure)
    verify(runCatching { WireLine.utf8(byteArrayOf(0xc0.toByte())) }.isFailure)
    println("$passed verificaciones de núcleo Kotlin aprobadas (sin Android ni mocks).")
}
