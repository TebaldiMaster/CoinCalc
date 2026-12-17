package com.tebaldi.coincalc
import com.tebaldi.coincalc.service.*
import org.junit.Assert.*
import org.junit.Test

class PaymentsTest {
    private val card = mapOf("country" to "BR", "pair" to "USD", "rate" to "5", "bank" to "Nubank", "product" to "nu")
    @Test fun estimate() {
        val quote = cardQuote("USD","BRL",7.0,card)!!
        assertEquals(107.64, 20 * quote.factor, 0.00001)
        assertEquals(40.0, 215.28 / quote.factor, 0.00001)
        val net = cardQuote("USD","BRL",7.0,card + mapOf("rate" to "5,20","spread" to "0"))!!
        assertEquals(quote.factor, net.factor, 0.00001)
    }
    @Test fun marketsAreIndependent() {
        assertEquals(38,markets.size)
        assertEquals(62,markets.values.sumOf { it.size })
        assertFalse("Nubank" in issuersFor("BRL","BR","Visa"))
        assertNull(cardQuote("BTC","BRL",55.0,card))
        assertTrue(cardQuote("USD","EUR",0.9,emptyMap())!!.partial)
        assertEquals(7.0,cardQuote("EUR","BRL",7.0,card)!!.rate,0.00001)
    }
    @Test fun deductions() {
        val s = AndroidAppSettings(wiseWithTax = true)
        assertTrue(s.useWise())
        assertFalse(s.copy(paying = true).useWise())
        assertFalse(s.copy(sourceView = "crypto").useWise())
        assertFalse(s.copy(fiatSource = "yahoo").useWise())
    }
}
