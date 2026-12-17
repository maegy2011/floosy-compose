package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.InstallmentPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class InstallmentEngineTest {

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
        minute: Int = 0
    ): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    private fun fixedPlan(
        amount: Double = 1000.0,
        count: Int = 4,
        firstDate: String = "2026-01-10 12:00",
        dueDay: Int = 10,
        posted: Int = 0
    ) = InstallmentPlan(
        id = "p1",
        cardId = "c1",
        name = "قسط",
        amount = amount,
        count = count,
        firstDate = firstDate,
        dueDay = dueDay,
        kind = "ثابت",
        rate = 0.0,
        posted = posted,
        dueMode = "ثابت"
    )

    private fun salaryPlan(
        amount: Double = 1000.0,
        count: Int = 4,
        firstDate: String = "2026-01-15 09:30",
        posted: Int = 0
    ) = InstallmentPlan(
        id = "p2",
        cardId = "c1",
        name = "مرتب",
        amount = amount,
        count = count,
        firstDate = firstDate,
        dueDay = 15,
        kind = "ثابت",
        rate = 0.0,
        posted = posted,
        dueMode = "مرتب"
    )

    // ─── amountAt / typeAt ───

    @Test
    fun `amountAt constant returns full amount each time`() {
        val plan = fixedPlan(amount = 500.0)
        assertEquals(500.0, InstallmentEngine.amountAt(plan, 0), 0.0001)
        assertEquals(500.0, InstallmentEngine.amountAt(plan, 3), 0.0001)
    }

    @Test
    fun `amountAt constant keeps negative sign`() {
        val plan = fixedPlan(amount = -250.0)
        assertEquals(-250.0, InstallmentEngine.amountAt(plan, 1), 0.0001)
    }

    @Test
    fun `amountAt declining subtracts rate and clamps at zero`() {
        val plan = fixedPlan(amount = 100.0, count = 5).copy(kind = "متناقص", rate = 30.0)
        assertEquals(100.0, InstallmentEngine.amountAt(plan, 0), 0.0001)
        assertEquals(70.0, InstallmentEngine.amountAt(plan, 1), 0.0001)
        assertEquals(40.0, InstallmentEngine.amountAt(plan, 2), 0.0001)
        assertEquals(10.0, InstallmentEngine.amountAt(plan, 3), 0.0001)
        assertEquals(0.0, InstallmentEngine.amountAt(plan, 4), 0.0001)
    }

    @Test
    fun `amountAt declining keeps negative sign`() {
        val plan = fixedPlan(amount = -100.0).copy(kind = "متناقص", rate = 40.0)
        assertEquals(-100.0, InstallmentEngine.amountAt(plan, 0), 0.0001)
        assertEquals(-60.0, InstallmentEngine.amountAt(plan, 1), 0.0001)
    }

    @Test
    fun `typeAt labels installment number out of count`() {
        val plan = fixedPlan(count = 6)
        assertEquals("قسط 1 من 6", InstallmentEngine.typeAt(plan, 0))
        assertEquals("قسط 4 من 6", InstallmentEngine.typeAt(plan, 3))
    }

    @Test
    fun `mode helpers detect arabic markers`() {
        assertTrue(InstallmentEngine.isDeclining(fixedPlan().copy(kind = "متناقص")))
        assertFalse(InstallmentEngine.isDeclining(fixedPlan().copy(kind = "ثابت")))
        assertTrue(InstallmentEngine.isSalaryMode(fixedPlan().copy(dueMode = "مرتب")))
        assertFalse(InstallmentEngine.isSalaryMode(fixedPlan().copy(dueMode = "ثابت")))
        assertFalse(InstallmentEngine.isDeclining(null))
        assertFalse(InstallmentEngine.isSalaryMode(null))
    }

    // ─── date helpers ───

    @Test
    fun `parseDate accepts known formats`() {
        val full = millis(2026, 2, 5, 14, 30)
        assertEquals(full, InstallmentEngine.parseDate("2026-03-05 14:30"))
        assertEquals(full, InstallmentEngine.parseDate("05-03-2026 14:30"))
        assertEquals(millis(2026, 2, 5, 0, 0), InstallmentEngine.parseDate("2026-03-05"))
        assertEquals(millis(2026, 2, 5, 0, 0), InstallmentEngine.parseDate("05-03-2026"))
    }

    @Test
    fun `parseDate rejects invalid input`() {
        assertEquals(0L, InstallmentEngine.parseDate(null))
        assertEquals(0L, InstallmentEngine.parseDate(""))
        assertEquals(0L, InstallmentEngine.parseDate("abc"))
        assertEquals(0L, InstallmentEngine.parseDate("2026-03-05 extra"))
    }

    @Test
    fun `parseDay adds noon for date without time`() {
        val dateOnly = "2026-03-05"
        assertEquals(
            InstallmentEngine.parseDate(dateOnly) + 12L * 3600L * 1000L,
            InstallmentEngine.parseDay(dateOnly)
        )
        val withTime = "2026-03-05 09:00"
        assertEquals(InstallmentEngine.parseDate(withTime), InstallmentEngine.parseDay(withTime))
    }

    @Test
    fun `flat removes newlines and trims`() {
        assertEquals("2026-03-05 14:30", InstallmentEngine.flat("2026-03-05\n14:30 "))
    }

    // ─── dueDate ───

    @Test
    fun `dueDate for k zero returns first date`() {
        val plan = fixedPlan(firstDate = "2026-01-31 09:15", dueDay = 31)
        assertEquals(millis(2026, 0, 31, 9, 15), InstallmentEngine.dueDate(plan, 0))
    }

    @Test
    fun `dueDate fixed clamps due day to month length`() {
        val plan = fixedPlan(firstDate = "2026-01-31 09:15", dueDay = 31)
        // فبراير 2026 = 28 يوم
        assertEquals(millis(2026, 1, 28, 9, 15), InstallmentEngine.dueDate(plan, 1))
    }

    @Test
    fun `dueDate fixed uses dueDay and preserved time`() {
        val plan = fixedPlan(firstDate = "2026-01-05 08:45", dueDay = 20)
        assertEquals(millis(2026, 1, 20, 8, 45), InstallmentEngine.dueDate(plan, 1))
        assertEquals(millis(2026, 2, 20, 8, 45), InstallmentEngine.dueDate(plan, 2))
    }

    @Test
    fun `dueDate invalid first date returns zero`() {
        val plan = fixedPlan(firstDate = "")
        assertEquals(0L, InstallmentEngine.dueDate(plan, 1))
    }

    @Test
    fun `dueDate salary mode follows salary post date with first time`() {
        val plan = salaryPlan()
        val dates = listOf("2026-02-25 10:00")
        val due = InstallmentEngine.dueDate(plan, 1, dates)
        assertEquals(millis(2026, 1, 25, 9, 30), due)
    }

    @Test
    fun `dueDate salary mode waits when salary month missing`() {
        val plan = salaryPlan()
        assertEquals(0L, InstallmentEngine.dueDate(plan, 1, listOf("2026-01-15 09:30")))
    }

    @Test
    fun `salaryStamp reads short dd-MM date with supplied year`() {
        val stamp = InstallmentEngine.salaryStamp(listOf("25-02"), 2026, 1)
        val cal = Calendar.getInstance()
        cal.timeInMillis = stamp
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(1, cal.get(Calendar.MONTH))
        assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `nextDue zero when plan finished`() {
        val plan = fixedPlan(count = 2, posted = 2)
        assertEquals(0L, InstallmentEngine.nextDue(plan))
    }

    // ─── salaryGaps ───

    @Test
    fun `salaryGaps lists missing months up to now`() {
        val plan = salaryPlan(count = 4)
        val dates = listOf("2026-01-20 10:00", "2026-02-20 10:00")
        val gaps = InstallmentEngine.salaryGaps(listOf(plan), dates, 2026, 2)
        assertEquals(listOf("مارس 2026"), gaps)
    }

    @Test
    fun `salaryGaps ignores future months`() {
        val plan = salaryPlan(count = 4)
        val gaps = InstallmentEngine.salaryGaps(listOf(plan), emptyList(), 2026, 0)
        // الشهر الحالي يناير: k يبدأ من 1 => فبراير وما بعده مستقبلي
        assertTrue(gaps.isEmpty())
    }

    @Test
    fun `salaryGaps ignores fixed plans`() {
        val gaps = InstallmentEngine.salaryGaps(listOf(fixedPlan()), emptyList(), 2026, 11)
        assertTrue(gaps.isEmpty())
    }

    @Test
    fun `gapsMsg formats empty and non empty`() {
        assertEquals("", InstallmentEngine.gapsMsg(emptyList()))
        assertEquals("", InstallmentEngine.gapsMsg(null))
        assertEquals(
            "برجاء اكمال تسجيل جدول المرتب اولا (مارس 2026)",
            InstallmentEngine.gapsMsg(listOf("مارس 2026"))
        )
        assertEquals(
            "برجاء اكمال تسجيل جدول المرتب اولا (مارس 2026، أبريل 2026)",
            InstallmentEngine.gapsMsg(listOf("مارس 2026", "أبريل 2026"))
        )
    }

    // ─── settle / remaining ───

    @Test
    fun `settle posts due installments up to today`() {
        val plan = fixedPlan(count = 4, firstDate = "2026-01-10 12:00", dueDay = 10)
        val today = millis(2026, 1, 15, 12, 0) // 15 فبراير
        val changed = InstallmentEngine.settle(listOf(plan), emptyList(), today)
        assertEquals(1, changed.size)
        assertEquals(2, changed[0].posted)
    }

    @Test
    fun `settle skips plans with nothing due`() {
        val plan = fixedPlan(count = 4, firstDate = "2026-01-10 12:00", dueDay = 10)
        val today = millis(2026, 0, 5, 12, 0) // قبل أول قسط
        val changed = InstallmentEngine.settle(listOf(plan), emptyList(), today)
        assertTrue(changed.isEmpty())
    }

    @Test
    fun `settle does not go past count`() {
        val plan = fixedPlan(count = 2, posted = 2)
        val changed = InstallmentEngine.settle(listOf(plan), emptyList(), millis(2030, 0, 1))
        assertTrue(changed.isEmpty())
    }

    @Test
    fun `settle salary mode waits for salary table`() {
        val plan = salaryPlan(count = 3)
        val dates = listOf("2026-01-20 10:00", "2026-02-20 10:00")
        val today = millis(2026, 2, 1, 12, 0) // أول مارس
        val changed = InstallmentEngine.settle(listOf(plan), dates, today)
        assertEquals(1, changed.size)
        assertEquals(2, changed[0].posted)
    }

    @Test
    fun `remaining sums unpaid installments`() {
        val plan = fixedPlan(amount = 200.0, count = 4, posted = 1)
        assertEquals(600.0, InstallmentEngine.remaining(plan), 0.0001)
    }

    @Test
    fun `remaining declining decreases per posted installment`() {
        val plan = fixedPlan(amount = 100.0, count = 4, posted = 2)
            .copy(kind = "متناقص", rate = 10.0)
        // الأقساط المتبقية: 80 + 70
        assertEquals(150.0, InstallmentEngine.remaining(plan), 0.0001)
    }

    @Test
    fun `reprocessed resets posted to zero`() {
        val plan = fixedPlan(posted = 3)
        assertEquals(0, InstallmentEngine.reprocessed(plan).posted)
    }

    @Test
    fun `sortedByFirstDate orders newest first`() {
        val older = fixedPlan(firstDate = "2026-01-01 12:00").copy(id = "old")
        val newer = fixedPlan(firstDate = "2026-06-01 12:00").copy(id = "new")
        val sorted = InstallmentEngine.sortedByFirstDate(listOf(older, newer))
        assertEquals(listOf("new", "old"), sorted.map { it.id })
    }
}
