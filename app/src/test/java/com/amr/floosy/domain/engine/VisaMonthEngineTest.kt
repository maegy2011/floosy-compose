package com.amr.floosy.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VisaMonthEngineTest {

    private val account = "1234567890123456"
    private val last4 = "3456"
    private val bank = "+201000000"

    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    private fun entry(addr: String, body: String, dt: Long) =
        VisaMonthEngine.SmsEntry(addr = addr, body = body, dt = dt)

    private fun debitBody(amount: String, card4: String = last4) =
        "Purchase debit $amount at Carrefour card $card4"

    private fun creditBody(amount: String, card4: String = last4) =
        "Credit $amount deposited to account $card4"

    private fun sampleEntries(): List<VisaMonthEngine.SmsEntry> = listOf(
        entry(bank, debitBody("250.00"), ts(2026, 11, 10, 12, 0)),
        entry(bank, creditBody("500.00"), ts(2026, 11, 25, 9, 30)),
        entry(bank, debitBody("70.00", card4 = "5678"), ts(2026, 11, 11, 12, 0)),
        entry(bank, "Ramadan Kareem", ts(2026, 11, 12, 12, 0)),
        entry(bank, debitBody("100.00"), ts(2026, 10, 5, 10, 0)),
        entry(bank, "تم سحب مبلغ 50.00 ريال من حسابك $last4", ts(2026, 11, 3, 8, 0))
    )

    // ─── مفاتيح الشهور ───

    @Test
    fun `shiftMonthKey moves forward across year boundary`() {
        assertEquals("2027-01", VisaMonthEngine.shiftMonthKey("2026-12", 1))
    }

    @Test
    fun `shiftMonthKey moves backward across year boundary`() {
        assertEquals("2025-12", VisaMonthEngine.shiftMonthKey("2026-01", -1))
    }

    @Test
    fun `shiftMonthKey handles multi-month delta`() {
        assertEquals("2025-05", VisaMonthEngine.shiftMonthKey("2026-06", -13))
        assertEquals("2027-03", VisaMonthEngine.shiftMonthKey("2026-12", 3))
    }

    @Test
    fun `shiftMonthKey returns empty for invalid key`() {
        assertEquals("", VisaMonthEngine.shiftMonthKey("abc", 1))
        assertEquals("", VisaMonthEngine.shiftMonthKey("", 1))
        assertEquals("", VisaMonthEngine.shiftMonthKey(null, 1))
    }

    @Test
    fun `shiftMonth moves reference months`() {
        assertEquals(
            VisaMonthEngine.MonthRef(2027, 0),
            VisaMonthEngine.shiftMonth(VisaMonthEngine.MonthRef(2026, 11), 1)
        )
        assertEquals(
            VisaMonthEngine.MonthRef(2025, 11),
            VisaMonthEngine.shiftMonth(VisaMonthEngine.MonthRef(2026, 0), -1)
        )
        assertEquals(
            VisaMonthEngine.MonthRef(2026, 6),
            VisaMonthEngine.shiftMonth(VisaMonthEngine.MonthRef(2026, 6), 0)
        )
    }

    @Test
    fun `monthKey and parseMonthKey round trip`() {
        val ref = VisaMonthEngine.MonthRef(2026, 11)
        val key = VisaMonthEngine.monthKey(ref)
        assertEquals("2026-12", key)
        assertEquals(ref, VisaMonthEngine.parseMonthKey(key))
        assertEquals(VisaMonthEngine.MonthRef(2026, 0), VisaMonthEngine.parseMonthKey("2026-01"))
    }

    @Test
    fun `parseMonthKey rejects invalid values`() {
        assertNull(VisaMonthEngine.parseMonthKey(null))
        assertNull(VisaMonthEngine.parseMonthKey(""))
        assertNull(VisaMonthEngine.parseMonthKey("abc"))
        assertNull(VisaMonthEngine.parseMonthKey("2026-13"))
        assertNull(VisaMonthEngine.parseMonthKey("2026-00"))
        assertNull(VisaMonthEngine.parseMonthKey("2026-12-01"))
    }

    @Test
    fun `monthKeyOf derives key from timestamp`() {
        assertEquals("2026-12", VisaMonthEngine.monthKeyOf(ts(2026, 11, 17, 7, 53)))
        assertEquals("2027-01", VisaMonthEngine.monthKeyOf(ts(2027, 0, 1, 0, 0)))
        assertEquals("", VisaMonthEngine.monthKeyOf(0L))
        assertEquals("", VisaMonthEngine.monthKeyOf(-5L))
    }

    @Test
    fun `monthLabelKey renders Arabic month name`() {
        assertEquals("ديسمبر 2026", VisaMonthEngine.monthLabelKey("2026-12"))
        assertEquals("يناير 2026", VisaMonthEngine.monthLabelKey("2026-01"))
        assertEquals("", VisaMonthEngine.monthLabelKey("bad"))
    }

    @Test
    fun `monthStart and inMonth match the requested month`() {
        val ref = VisaMonthEngine.MonthRef(2026, 11)
        assertEquals(ts(2026, 11, 1, 0, 0), VisaMonthEngine.monthStart(ref))
        assertTrue(VisaMonthEngine.inMonth(ts(2026, 11, 1, 0, 0), ref))
        assertTrue(VisaMonthEngine.inMonth(ts(2026, 11, 31, 23, 59), ref))
        assertFalse(VisaMonthEngine.inMonth(ts(2026, 10, 30, 23, 59), ref))
        assertFalse(VisaMonthEngine.inMonth(ts(2027, 0, 1, 0, 0), ref))
        assertFalse(VisaMonthEngine.inMonth(0L, ref))
    }

    // ─── النصوص والأرقام ───

    @Test
    fun `normalizeDigits converts arabic and persian digits`() {
        assertEquals("1234567890", VisaMonthEngine.normalizeDigits("١٢٣٤٥٦٧٨٩٠"))
        assertEquals("1234", VisaMonthEngine.normalizeDigits("۱٬۲۳۴").filter { it.isDigit() })
        assertEquals("abc", VisaMonthEngine.normalizeDigits("abc"))
        assertEquals("", VisaMonthEngine.normalizeDigits(null))
    }

    @Test
    fun `formatMoney prints two decimals with grouping`() {
        assertEquals("1,234.50", VisaMonthEngine.formatMoney(1234.5))
        assertEquals("0.00", VisaMonthEngine.formatMoney(0.0))
        assertEquals("-50.25", VisaMonthEngine.formatMoney(-50.25))
    }

    // ─── فلترة الحساب ───

    @Test
    fun `accountKeys includes the full number and last four digits`() {
        assertEquals(listOf("1234567890123456", "3456"), VisaMonthEngine.accountKeys(account))
        assertEquals(listOf("3456"), VisaMonthEngine.accountKeys("3456"))
        assertEquals(emptyList<String>(), VisaMonthEngine.accountKeys("12"))
        assertEquals(emptyList<String>(), VisaMonthEngine.accountKeys(""))
        assertEquals(emptyList<String>(), VisaMonthEngine.accountKeys(null))
    }

    @Test
    fun `accountKeys normalizes arabic digits`() {
        assertEquals(listOf("1234567890123456", "3456"), VisaMonthEngine.accountKeys("١٢٣٤٥٦٧٨٩٠١٢٣٤٥٦"))
    }

    @Test
    fun `matchesAccount accepts full number and last four digits`() {
        assertTrue(VisaMonthEngine.matchesAccount("card $last4 purchase", account))
        assertTrue(VisaMonthEngine.matchesAccount("transfer to $account", account))
        assertFalse(VisaMonthEngine.matchesAccount("card 9999 purchase", account))
        assertFalse(VisaMonthEngine.matchesAccount("", account))
    }

    @Test
    fun `matchesAccount without a usable account accepts everything`() {
        assertTrue(VisaMonthEngine.matchesAccount("anything", ""))
        assertTrue(VisaMonthEngine.matchesAccount("anything", "12"))
        assertTrue(VisaMonthEngine.matchesAccount("anything", null))
    }

    @Test
    fun `matchesAccount accepts arabic digits in the body`() {
        assertTrue(VisaMonthEngine.matchesAccount("بطاقة ٣٤٥٦ خصم", account))
    }

    // ─── التصنيف ───

    @Test
    fun `classify prefers the parser type`() {
        assertEquals(VisaMonthEngine.TYPE_DEBIT, VisaMonthEngine.classify("purchase", "debit"))
        assertEquals(VisaMonthEngine.TYPE_CREDIT, VisaMonthEngine.classify("refund", "credit"))
    }

    @Test
    fun `classify falls back to keywords`() {
        assertEquals(VisaMonthEngine.TYPE_DEBIT, VisaMonthEngine.classify("Purchase debit 250.00", null))
        assertEquals(VisaMonthEngine.TYPE_DEBIT, VisaMonthEngine.classify("تم خصم مبلغ 100", null))
        assertEquals(VisaMonthEngine.TYPE_DEBIT, VisaMonthEngine.classify("تم سحب 50", null))
        assertEquals(VisaMonthEngine.TYPE_CREDIT, VisaMonthEngine.classify("تم إيداع مبلغ 200", null))
        assertEquals(VisaMonthEngine.TYPE_CREDIT, VisaMonthEngine.classify("Cashback 10", null))
    }

    @Test
    fun `classify returns unknown when nothing matches`() {
        assertEquals(VisaMonthEngine.TYPE_UNKNOWN, VisaMonthEngine.classify("تحويل 100 لحساب", null))
        assertEquals(VisaMonthEngine.TYPE_UNKNOWN, VisaMonthEngine.classify("", null))
        assertEquals(VisaMonthEngine.TYPE_UNKNOWN, VisaMonthEngine.classify(null, null))
        assertEquals(VisaMonthEngine.TYPE_UNKNOWN, VisaMonthEngine.classify("تم تحويل 100", "other"))
    }

    @Test
    fun `typeLabel renders Arabic labels`() {
        assertEquals("خصم", VisaMonthEngine.typeLabel(VisaMonthEngine.TYPE_DEBIT))
        assertEquals("إضافة", VisaMonthEngine.typeLabel(VisaMonthEngine.TYPE_CREDIT))
        assertEquals("غير محدد", VisaMonthEngine.typeLabel(VisaMonthEngine.TYPE_UNKNOWN))
        assertEquals("غير محدد", VisaMonthEngine.typeLabel(null))
    }

    // ─── تحويل الرسالة لصف ───

    @Test
    fun `parseRow builds a debit row from a purchase sms`() {
        val t = ts(2026, 11, 10, 12, 0)
        val row = VisaMonthEngine.parseRow(entry(bank, debitBody("250.00"), t))
        assertNotNull(row)
        val r = row!!
        assertEquals(250.0, r.amount, 0.0001)
        assertTrue(r.isDebit)
        assertTrue(r.isClassified)
        assertEquals(-250.0, r.signedAmount, 0.0001)
        assertEquals(bank, r.sender)
        assertEquals(VisaMonthEngine.fmt(t), r.dateTime)
        assertEquals(t, r.stamp)
        assertEquals(last4, r.account)
    }

    @Test
    fun `parseRow builds a credit row`() {
        val row = VisaMonthEngine.parseRow(entry(bank, creditBody("500.00"), ts(2026, 11, 25, 9, 30)))
        assertNotNull(row)
        val r = row!!
        assertEquals(500.0, r.amount, 0.0001)
        assertTrue(r.isCredit)
        assertEquals(500.0, r.signedAmount, 0.0001)
    }

    @Test
    fun `parseRow labels an empty sender as unknown`() {
        val row = VisaMonthEngine.parseRow(entry(" ", debitBody("10.00"), ts(2026, 11, 1, 8, 0)))
        assertNotNull(row)
        assertEquals(VisaMonthEngine.UNKNOWN_SENDER, row!!.sender)
    }

    @Test
    fun `parseRow returns null when there is no amount or no date`() {
        assertNull(VisaMonthEngine.parseRow(entry(bank, "Ramadan Kareem", ts(2026, 11, 12, 12, 0))))
        assertNull(VisaMonthEngine.parseRow(entry(bank, "", ts(2026, 11, 12, 12, 0))))
        assertNull(VisaMonthEngine.parseRow(entry(bank, debitBody("250.00"), 0L)))
    }

    @Test
    fun `parseRow keeps unknown classification rows`() {
        val row = VisaMonthEngine.parseRow(entry(bank, "تحويل 100 لحساب $last4", ts(2026, 11, 5, 8, 0)))
        assertNotNull(row)
        val r = row!!
        assertEquals(VisaMonthEngine.TYPE_UNKNOWN, r.type)
        assertFalse(r.isClassified)
        assertEquals(0.0, r.signedAmount, 0.0001)
    }

    // ─── التجميع الشهري ───

    @Test
    fun `rowsForCard filters by account and sorts newest first`() {
        val rows = VisaMonthEngine.rowsForCard(sampleEntries(), account)
        // 4 صفوف: خصم ديسمبر، إضافة ديسمبر، خصم نوفمبر، خصم عربي ديسمبر
        assertEquals(4, rows.size)
        assertTrue(rows.all { it.stamp > 0L })
        for (i in 0 until rows.size - 1) {
            assertTrue(rows[i].stamp >= rows[i + 1].stamp)
        }
        assertEquals(500.0, rows[0].amount, 0.0001)
        assertEquals(250.0, rows[1].amount, 0.0001)
        assertEquals(50.0, rows[2].amount, 0.0001)
        assertEquals(100.0, rows[3].amount, 0.0001)
    }

    @Test
    fun `rowsForCard skips non-transaction messages`() {
        val rows = VisaMonthEngine.rowsForCard(
            listOf(entry(bank, "Ramadan Kareem", ts(2026, 11, 12, 12, 0))),
            account
        )
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `groupByMonth groups rows by yyyy-MM ascending`() {
        val grouped = VisaMonthEngine.groupByMonth(sampleEntries(), account)
        assertEquals(listOf("2026-11", "2026-12"), grouped.keys.toList())
        assertEquals(1, grouped["2026-11"]!!.size)
        assertEquals(3, grouped["2026-12"]!!.size)
    }

    @Test
    fun `months lists available month keys ascending`() {
        assertEquals(listOf("2026-11", "2026-12"), VisaMonthEngine.months(sampleEntries(), account))
        assertTrue(VisaMonthEngine.months(emptyList(), account).isEmpty())
    }

    @Test
    fun `rowsForMonth returns only the requested month`() {
        val dec = VisaMonthEngine.rowsForMonth(sampleEntries(), account, "2026-12")
        assertEquals(3, dec.size)
        assertTrue(dec.all { VisaMonthEngine.monthKeyOf(it.stamp) == "2026-12" })
        assertTrue(VisaMonthEngine.rowsForMonth(sampleEntries(), account, "2025-01").isEmpty())
    }

    @Test
    fun `rows of another card are excluded`() {
        val entries = listOf(entry(bank, debitBody("70.00", card4 = "5678"), ts(2026, 11, 11, 12, 0)))
        assertTrue(VisaMonthEngine.rowsForCard(entries, account).isEmpty())
    }

    // ─── المجاميع والملخص ───

    @Test
    fun `debitTotal and creditTotal sum the right rows`() {
        val rows = VisaMonthEngine.rowsForMonth(sampleEntries(), account, "2026-12")
        assertEquals(300.0, VisaMonthEngine.debitTotal(rows), 0.0001)
        assertEquals(500.0, VisaMonthEngine.creditTotal(rows), 0.0001)
    }

    @Test
    fun `summarize computes debit credit and net`() {
        val rows = VisaMonthEngine.rowsForMonth(sampleEntries(), account, "2026-12")
        val s = VisaMonthEngine.summarize("2026-12", rows)
        assertEquals("2026-12", s.key)
        assertEquals(300.0, s.debit, 0.0001)
        assertEquals(500.0, s.credit, 0.0001)
        assertEquals(200.0, s.net, 0.0001)
        assertEquals(3, s.count)
        assertEquals(0, s.unknownCount)
        assertFalse(s.isEmpty)
    }

    @Test
    fun `summarize counts unknown rows without adding them to totals`() {
        val rows = listOf(
            VisaMonthEngine.VisaMonthRow(amount = 100.0, type = VisaMonthEngine.TYPE_UNKNOWN, stamp = ts(2026, 11, 5, 8, 0)),
            VisaMonthEngine.VisaMonthRow(amount = 40.0, type = VisaMonthEngine.TYPE_DEBIT, stamp = ts(2026, 11, 6, 8, 0))
        )
        val s = VisaMonthEngine.summarize("2026-12", rows)
        assertEquals(40.0, s.debit, 0.0001)
        assertEquals(0.0, s.credit, 0.0001)
        assertEquals(1, s.unknownCount)
        assertEquals(2, s.count)
    }

    @Test
    fun `monthSummary reads totals for a single month`() {
        val dec = VisaMonthEngine.monthSummary(sampleEntries(), account, "2026-12")
        assertEquals(300.0, dec.debit, 0.0001)
        assertEquals(500.0, dec.credit, 0.0001)
        assertEquals(200.0, dec.net, 0.0001)

        val nov = VisaMonthEngine.monthSummary(sampleEntries(), account, "2026-11")
        assertEquals(100.0, nov.debit, 0.0001)
        assertEquals(0.0, nov.credit, 0.0001)
        assertEquals(-100.0, nov.net, 0.0001)
    }

    @Test
    fun `empty summary is empty with zero totals`() {
        val s = VisaMonthEngine.MonthSummary()
        assertTrue(s.isEmpty)
        assertEquals(0, s.count)
        assertEquals(0.0, s.debit, 0.0001)
        assertEquals(0.0, s.credit, 0.0001)
        assertEquals(0.0, s.net, 0.0001)
    }

    // ─── تصنيف المرسلين ───

    @Test
    fun `senderCounts sorts by count descending then sender`() {
        val entries = listOf(
            entry("BANK", "a", 1L),
            entry("BANK", "b", 2L),
            entry("Voda", "c", 3L),
            entry("Voda", "d", 4L),
            entry("", "e", 5L),
            entry("Etisal", "f", 6L)
        )
        val counts = VisaMonthEngine.senderCounts(entries)
        assertEquals(4, counts.size)
        assertEquals(VisaMonthEngine.SenderCount("BANK", 2), counts[0])
        assertEquals(VisaMonthEngine.SenderCount("Voda", 2), counts[1])
        assertEquals(VisaMonthEngine.SenderCount("Etisal", 1), counts[2])
        assertEquals(VisaMonthEngine.SenderCount(VisaMonthEngine.UNKNOWN_SENDER, 1), counts[3])
    }

    @Test
    fun `senderCounts is empty for no messages`() {
        assertTrue(VisaMonthEngine.senderCounts(emptyList()).isEmpty())
    }

    @Test
    fun `totalMessages counts all entries`() {
        assertEquals(6, VisaMonthEngine.totalMessages(sampleEntries()))
        assertEquals(0, VisaMonthEngine.totalMessages(emptyList()))
    }
}
