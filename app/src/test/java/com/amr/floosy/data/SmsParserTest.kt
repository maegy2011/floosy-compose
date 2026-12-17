package com.amr.floosy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SmsParserTest {

    @Test
    fun `parses amount with SAR`() {
        val r = SmsParser.parse("Your account debited SAR 123.45 at Store")
        assertEquals(123.45, r.amount!!, 0.001)
        assertEquals("SAR", r.currency)
        assertEquals("debit", r.type)
    }

    @Test
    fun `parses amount with riyal Arabic`() {
        val r = SmsParser.parse("تم سحب مبلغ 50.00 ريال من حسابك")
        assertEquals(50.0, r.amount!!, 0.001)
        assertEquals("SAR", r.currency)
        assertEquals("debit", r.type)
    }

    @Test
    fun `parses credit`() {
        val r = SmsParser.parse("Credit 200 USD deposited to account 1234")
        assertEquals(200.0, r.amount!!, 0.001)
        assertEquals("USD", r.currency)
        assertEquals("credit", r.type)
        assertEquals("1234", r.account)
    }

    @Test
    fun `returns null amount when no number`() {
        val r = SmsParser.parse("no numbers here")
        assertEquals(null, r.amount)
    }

    @Test
    fun `parseAll returns list`() {
        val list = SmsParser.parseAll(listOf("SAR 10", "SAR 20"))
        assertEquals(2, list.size)
        assertNotNull(list[0].amount)
    }
}