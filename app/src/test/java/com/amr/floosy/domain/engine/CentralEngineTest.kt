package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.SalaryPost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CentralEngineTest {

    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    private fun manual(
        amount: Double,
        dateTime: String,
        purpose: String = "تحويل",
        id: Long = 0L,
        stamp: Long = 0L
    ) = CentralManual(
        id = id,
        centralCardId = "main",
        amount = amount,
        dateTime = dateTime,
        stamp = stamp,
        purpose = purpose
    )

    private fun post(amount: Double, dateTime: String) =
        SalaryPost(id = 0L, amount = amount, dateTime = dateTime)

    // ─── حساب الشهور ───

    @Test
    fun `shiftMonth moves forward across year boundary`() {
        assertEquals(
            CentralEngine.MonthRef(2027, 0),
            CentralEngine.shiftMonth(CentralEngine.MonthRef(2026, 11), 1)
        )
    }

    @Test
    fun `shiftMonth moves backward across year boundary`() {
        assertEquals(
            CentralEngine.MonthRef(2025, 11),
            CentralEngine.shiftMonth(CentralEngine.MonthRef(2026, 0), -1)
        )
    }

    @Test
    fun `shiftMonth handles multi-month negative delta`() {
        assertEquals(
            CentralEngine.MonthRef(2025, 4),
            CentralEngine.shiftMonth(CentralEngine.MonthRef(2026, 5), -13)
        )
    }

    @Test
    fun `shiftMonth zero delta keeps month`() {
        val ref = CentralEngine.MonthRef(2026, 6)
        assertEquals(ref, CentralEngine.shiftMonth(ref, 0))
    }

    @Test
    fun `monthLabel uses Arabic month names`() {
        assertEquals("يناير 2026", CentralEngine.monthLabel(CentralEngine.MonthRef(2026, 0)))
        assertEquals("ديسمبر 2026", CentralEngine.monthLabel(CentralEngine.MonthRef(2026, 11)))
        assertEquals("أغسطس 2025", CentralEngine.monthLabel(CentralEngine.MonthRef(2025, 7)))
    }

    @Test
    fun `monthKey and parseMonthKey round trip`() {
        val ref = CentralEngine.MonthRef(2026, 11)
        val key = CentralEngine.monthKey(ref)
        assertEquals("2026-12", key)
        assertEquals(ref, CentralEngine.parseMonthKey(key))
        assertEquals(CentralEngine.MonthRef(2026, 0), CentralEngine.parseMonthKey("2026-01"))
    }

    @Test
    fun `parseMonthKey rejects invalid values`() {
        assertNull(CentralEngine.parseMonthKey(null))
        assertNull(CentralEngine.parseMonthKey(""))
        assertNull(CentralEngine.parseMonthKey("abc"))
        assertNull(CentralEngine.parseMonthKey("2026-13"))
        assertNull(CentralEngine.parseMonthKey("2026-00"))
    }

    // ─── أدوات التاريخ ───

    @Test
    fun `parseDate accepts stored and legacy formats`() {
        val a = CentralEngine.parseDate("2026-12-17 07:37")
        val b = CentralEngine.parseDate("17-12-2026 07:37")
        val c = CentralEngine.parseDate("2026-12-17")
        assertTrue(a > 0L)
        assertEquals(a, b)
        assertTrue(c > 0L)
        assertEquals(0L, CentralEngine.parseDate("not a date"))
        assertEquals(0L, CentralEngine.parseDate(""))
        assertEquals(0L, CentralEngine.parseDate(null))
    }

    @Test
    fun `oneLine and twoLines split date and time`() {
        assertEquals("2026-12-17 · 07:37", CentralEngine.oneLine("2026-12-17 07:37"))
        assertEquals("2026-12-17\n07:37", CentralEngine.twoLines("2026-12-17 07:37"))
        assertEquals("2026-12-17", CentralEngine.oneLine("2026-12-17"))
        assertEquals("", CentralEngine.oneLine(null))
    }

    @Test
    fun `inMonth matches only the requested month`() {
        val ref = CentralEngine.MonthRef(2026, 11)
        assertTrue(CentralEngine.inMonth(ts(2026, 11, 1, 0, 0), ref))
        assertTrue(CentralEngine.inMonth(ts(2026, 11, 31, 23, 59), ref))
        assertFalse(CentralEngine.inMonth(ts(2026, 10, 30, 23, 59), ref))
        assertFalse(CentralEngine.inMonth(ts(2027, 0, 1, 0, 0), ref))
        assertFalse(CentralEngine.inMonth(0L, ref))
    }

    @Test
    fun `monthStart is the first moment of the month`() {
        assertEquals(ts(2026, 11, 1, 0, 0), CentralEngine.monthStart(CentralEngine.MonthRef(2026, 11)))
        assertEquals(ts(2027, 0, 1, 0, 0), CentralEngine.monthStart(CentralEngine.MonthRef(2027, 0)))
    }

    // ─── الأرقام ───

    @Test
    fun `normNum converts Arabic digits and separators`() {
        assertEquals("1234.50", CentralEngine.normNum("١٢٣٤٫٥٠"))
        assertEquals("1200", CentralEngine.normNum("1,200"))
        assertEquals("1234.5", CentralEngine.normNum("۱٬۲۳۴٫۵"))
    }

    @Test
    fun `parseAmount parses arabic and western digits`() {
        assertEquals(1234.5, CentralEngine.parseAmount("١٢٣٤٫٥") ?: 0.0, 0.0001)
        assertEquals(1200.0, CentralEngine.parseAmount("1,200") ?: 0.0, 0.0001)
        assertEquals(50.0, CentralEngine.parseAmount("50.0") ?: 0.0, 0.0001)
        assertNull(CentralEngine.parseAmount(""))
        assertNull(CentralEngine.parseAmount("abc"))
        assertNull(CentralEngine.parseAmount(null))
    }

    // ─── مجموع الحركات اليدوية بالشهر ───

    @Test
    fun `sumForMonth filters entries by month`() {
        val manuals = listOf(
            manual(500.0, "2026-12-05 10:00"),
            manual(-120.0, "2026-12-20 18:00"),
            manual(300.0, "2026-11-30 23:00"),
            manual(900.0, "2027-01-01 00:10")
        )
        assertEquals(380.0, CentralEngine.sumForMonth(manuals, CentralEngine.MonthRef(2026, 11)), 0.0001)
        assertEquals(300.0, CentralEngine.sumForMonth(manuals, CentralEngine.MonthRef(2026, 10)), 0.0001)
        assertEquals(900.0, CentralEngine.sumForMonth(manuals, CentralEngine.MonthRef(2027, 0)), 0.0001)
    }

    @Test
    fun `sumForMonth skips salary-purpose manuals`() {
        val manuals = listOf(
            manual(3000.0, "2026-12-01 12:00", purpose = "المرتب"),
            manual(200.0, "2026-12-02 12:00", purpose = "تحويل")
        )
        assertEquals(200.0, CentralEngine.sumForMonth(manuals, CentralEngine.MonthRef(2026, 11)), 0.0001)
    }

    // ─── المرتب ───

    @Test
    fun `salaryStamp returns the earliest salary in the month`() {
        val posts = listOf(
            post(3000.0, "2026-12-25 12:00"),
            post(3000.0, "2026-12-05 12:00"),
            post(3000.0, "2026-11-05 12:00")
        )
        assertEquals(ts(2026, 11, 5, 12, 0), CentralEngine.salaryStamp(posts, CentralEngine.MonthRef(2026, 11)))
        assertEquals(0L, CentralEngine.salaryStamp(posts, CentralEngine.MonthRef(2026, 10)))
    }

    @Test
    fun `salaryDay renders the day or a dash`() {
        val posts = listOf(post(3000.0, "2026-12-25 12:00"))
        assertEquals("25", CentralEngine.salaryDay(posts, CentralEngine.MonthRef(2026, 11)))
        assertEquals("—", CentralEngine.salaryDay(posts, CentralEngine.MonthRef(2026, 10)))
        assertEquals("—", CentralEngine.salaryDay(emptyList(), CentralEngine.MonthRef(2026, 11)))
    }

    @Test
    fun `hasSalary true only for the month with a post`() {
        val posts = listOf(post(3000.0, "2026-12-25 12:00"))
        assertTrue(CentralEngine.hasSalary(posts, CentralEngine.MonthRef(2026, 11)))
        assertFalse(CentralEngine.hasSalary(posts, CentralEngine.MonthRef(2027, 0)))
    }

    // ─── صفوف الشهر ───

    @Test
    fun `monthRows sorts newest first and salary last`() {
        val manuals = listOf(
            manual(100.0, "2026-12-03 10:00", id = 1),
            manual(200.0, "2026-12-10 10:00", id = 2),
            manual(300.0, "2026-11-15 10:00", id = 3)
        )
        val posts = listOf(post(3000.0, "2026-12-05 12:00"))
        val rows = CentralEngine.monthRows(manuals, posts, CentralEngine.MonthRef(2026, 11))

        assertEquals(3, rows.size)
        assertEquals(200.0, rows[0].amount, 0.0001)
        assertEquals(100.0, rows[1].amount, 0.0001)
        assertTrue(rows[2].isSalary)
        assertEquals(CentralEngine.SALARY_TYPE, rows[2].type)
        assertEquals("تحويل", rows[0].type)
    }

    @Test
    fun `monthRows excludes entries before the start cutoff`() {
        val start = ts(2026, 11, 6, 0, 0)
        val manuals = listOf(
            manual(100.0, "2026-12-03 10:00", id = 1),
            manual(200.0, "2026-12-10 10:00", id = 2)
        )
        val rows = CentralEngine.monthRows(manuals, emptyList(), CentralEngine.MonthRef(2026, 11), start)
        assertEquals(1, rows.size)
        assertEquals(200.0, rows[0].amount, 0.0001)
    }

    @Test
    fun `monthRows falls back to manual stamp when dateTime is unreadable`() {
        val m = manual(150.0, "???", id = 1, stamp = ts(2026, 11, 9, 9, 0))
        val rows = CentralEngine.monthRows(listOf(m), emptyList(), CentralEngine.MonthRef(2026, 11))
        assertEquals(1, rows.size)
        assertEquals(150.0, rows[0].amount, 0.0001)
    }

    // ─── دمج الرصيد الافتتاحي ───

    @Test
    fun `previousBalance adds opening and prior manual entries`() {
        val manuals = listOf(
            manual(-200.0, "2026-11-20 12:00"),
            manual(50.0, "2026-12-02 12:00")
        )
        val prev = CentralEngine.previousBalance(
            manuals = manuals,
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 1000.0
        )
        assertEquals(800.0, prev, 0.0001)
    }

    @Test
    fun `previousBalance ignores entries before start date`() {
        val start = ts(2026, 11, 1, 0, 0)
        val manuals = listOf(
            manual(-200.0, "2026-11-20 12:00"),
            manual(50.0, "2026-12-02 12:00")
        )
        val prev = CentralEngine.previousBalance(
            manuals = manuals,
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 1000.0,
            start = start
        )
        assertEquals(1000.0, prev, 0.0001)
    }

    @Test
    fun `previousBalance includes salaries before the month`() {
        val posts = listOf(post(3000.0, "2026-11-25 12:00"), post(3000.0, "2026-12-25 12:00"))
        val prev = CentralEngine.previousBalance(
            manuals = emptyList(),
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 100.0,
            posts = posts
        )
        assertEquals(3100.0, prev, 0.0001)
    }

    // ─── ملخص الشهر ───

    @Test
    fun `monthSummary combines opening previous rows and salary`() {
        val manuals = listOf(
            manual(500.0, "2026-12-05 10:00", id = 1),
            manual(-300.0, "2026-11-10 10:00", id = 2)
        )
        val posts = listOf(post(3000.0, "2026-12-25 12:00"))
        val s = CentralEngine.monthSummary(
            manuals = manuals,
            posts = posts,
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 1000.0
        )
        assertEquals(700.0, s.previous, 0.0001)
        assertEquals(500.0, s.manualSum, 0.0001)
        assertEquals(3000.0, s.salarySum, 0.0001)
        assertEquals(4200.0, s.total, 0.0001)
        assertEquals(2, s.rows.size)
        assertTrue(s.hasSalary)
        assertFalse(s.salaryMissing)
    }

    @Test
    fun `monthSummary marks missing salary`() {
        val s = CentralEngine.monthSummary(
            manuals = listOf(manual(250.0, "2026-12-05 10:00", id = 1)),
            posts = emptyList(),
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 0.0
        )
        assertFalse(s.hasSalary)
        assertTrue(s.salaryMissing)
        assertEquals(250.0, s.total, 0.0001)
    }

    @Test
    fun `monthSummary with start cutoff does not double count mid-month entries`() {
        val start = ts(2026, 11, 6, 12, 0)
        val manuals = listOf(
            manual(100.0, "2026-12-03 10:00", id = 1),
            manual(200.0, "2026-12-10 10:00", id = 2)
        )
        val s = CentralEngine.monthSummary(
            manuals = manuals,
            posts = emptyList(),
            ref = CentralEngine.MonthRef(2026, 11),
            opening = 1000.0,
            start = start
        )
        assertEquals(1000.0, s.previous, 0.0001)
        assertEquals(200.0, s.manualSum, 0.0001)
        assertEquals(1200.0, s.total, 0.0001)
    }
}
