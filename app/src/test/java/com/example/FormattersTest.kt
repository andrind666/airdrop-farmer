package com.example

import com.airdropfarmer.app.data.local.CurrencyOption
import com.airdropfarmer.app.ui.components.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun `money formats usd positive and negative correctly`() {
        assertEquals("+$1,250.50", Formatters.money(1250.5, CurrencyOption.USD, showSign = true))
        assertEquals("-$42.00", Formatters.money(-42.0, CurrencyOption.USD, showSign = true))
        assertEquals("$0.00", Formatters.money(0.0, CurrencyOption.USD))
    }

    @Test
    fun `money converts to idr without decimals`() {
        val result = Formatters.money(10.0, CurrencyOption.IDR)
        assertTrue(result.startsWith("Rp"))
        assertTrue(!result.contains("."))
    }

    @Test
    fun `days remaining returns TBD for null deadline`() {
        assertEquals("TBD", Formatters.daysRemaining(null))
        assertEquals("No deadline", Formatters.shortDate(null))
    }
}
