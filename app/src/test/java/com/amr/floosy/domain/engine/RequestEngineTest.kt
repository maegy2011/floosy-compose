package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.SchedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RequestEngineTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    // ─── توحيد النص ───

    @Test
    fun normalizeDigits_mapsArabicAndPersianDigits() {
        assertEquals("0123456789", RequestEngine.normalizeDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("0123456789", RequestEngine.normalizeDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("250.5", RequestEngine.normalizeDigits("٢٥٠٫٥"))
    }

    @Test
    fun tidy_unifiesHamzaAndTaaMarbuta() {
        assertEquals("احمد", RequestEngine.tidy("أحمد"))
        assertEquals("مدرسه", RequestEngine.tidy("مدرسة"))
        assertEquals("علي", RequestEngine.tidy("على"))
    }

    // ─── مطابقة القوالب ───

    @Test
    fun keys_dropsNumbersAndUnits() {
        val keys = RequestEngine.keys("تم خصم 500 جنيه من حسابك")
        assertEquals(listOf("تم", "خصم", "من", "حسابك"), keys)
    }

    @Test
    fun hit_matchesDespiteDifferentAmountsAndDigits() {
        val template = "تم خصم جنيه من حسابك"
        assertTrue(RequestEngine.hit(template, "تم خصم مبلغ ٢٥٠٫٥ جنيه من حسابك"))
        assertTrue(RequestEngine.hit(template, "تم خصم مبلغ 250 جنيه من حسابك"))
    }

    @Test
    fun hit_rejectsMissingWordOrEmptyTemplate() {
        val template = "تم خصم جنيه من حسابك"
        assertFalse(RequestEngine.hit(template, "تم خصم مبلغ 250 جنيه"))
        assertFalse(RequestEngine.hit("", "تم خصم 250 جنيه من حسابك"))
        assertFalse(RequestEngine.hit("500 جنيه", "تم خصم 250 جنيه"))
        assertFalse(RequestEngine.hit(template, null))
    }

    @Test
    fun firstMatch_returnsFirstMatchingTemplate() {
        val templates = listOf("فاتورة كهرباء", "تم خصم من حسابك")
        assertEquals("تم خصم من حسابك", RequestEngine.firstMatch(templates, "تم خصم 100 جنيه من حسابك"))
        assertNull(RequestEngine.firstMatch(templates, "رسالة عادية"))
    }

    // ─── عتبة الرصيد ───

    @Test
    fun shouldShow_respectsThresholdAndSnoozeAndDismissed() {
        val now = millis(2026, Calendar.FEBRUARY, 1)

        // عتبة صفر = غير مفعل
        assertFalse(RequestEngine.shouldShow(0.0, 100.0, 0.0, false, 0L, now))
        // الرصيد أعلى من العتبة
        assertFalse(RequestEngine.shouldShow(500.0, 500.0, 0.0, false, 0L, now))
        assertFalse(RequestEngine.shouldShow(500.0, 700.0, 0.0, false, 0L, now))
        // الرصيد أقل من العتبة
        assertTrue(RequestEngine.shouldShow(500.0, 400.0, 0.0, false, 0L, now))
        // مؤجل
        assertFalse(RequestEngine.shouldShow(500.0, 400.0, 0.0, false, now + 1000L, now))
        // تجاوز قيمة التجاهل
        assertFalse(RequestEngine.shouldShow(500.0, 400.0, 400.0, true, 0L, now))
        assertFalse(RequestEngine.shouldShow(500.0, 450.0, 400.0, true, 0L, now))
        assertTrue(RequestEngine.shouldShow(500.0, 350.0, 400.0, true, 0L, now))
    }

    @Test
    fun isSnoozed_comparesUntilWithNow() {
        assertTrue(RequestEngine.isSnoozed(2000L, 1000L))
        assertFalse(RequestEngine.isSnoozed(1000L, 1000L))
        assertFalse(RequestEngine.isSnoozed(0L, 1000L))
    }

    // ─── الإشعارات المجدولة ───

    @Test
    fun fixedDues_once_pastDueShowsAndDismissedHides() {
        val now = millis(2026, Calendar.FEBRUARY, 1)
        val item = SchedItem(id = "s1", text = "قسط", mode = 1, dt = "2026-01-10 12:00")

        val dues = RequestEngine.fixedDues(item, now, emptySet())
        assertEquals(1, dues.size)
        assertEquals("s1_once", dues[0].key)
        assertEquals("قسط", dues[0].text)

        assertTrue(RequestEngine.fixedDues(item, now, setOf("s1_once")).isEmpty())
        assertTrue(RequestEngine.fixedDues(item.copy(dt = "2026-03-10 12:00"), now, emptySet()).isEmpty())
    }

    @Test
    fun fixedDues_repeatGeneratesOnePerMonth() {
        val now = millis(2026, Calendar.MARCH, 15)
        val item = SchedItem(id = "s2", text = "ايجار", mode = 1, dt = "2026-01-10 12:00", repeat = true)

        val dues = RequestEngine.fixedDues(item, now, emptySet())
        assertEquals(3, dues.size)
        assertEquals(listOf("s2_2026-1", "s2_2026-2", "s2_2026-3"), dues.map { it.key })
        assertTrue(dues[0].stamp < dues[1].stamp)

        val afterDismiss = RequestEngine.fixedDues(item, now, setOf("s2_2026-2"))
        assertEquals(2, afterDismiss.size)
        assertTrue(afterDismiss.none { it.key == "s2_2026-2" })
    }

    @Test
    fun fixedDues_repeatSkipsFutureDayInCurrentMonth() {
        val now = millis(2026, Calendar.MARCH, 15)
        val item = SchedItem(id = "s3", text = "فاتورة", mode = 1, dt = "2026-01-20 12:00", repeat = true)
        val dues = RequestEngine.fixedDues(item, now, emptySet())
        assertEquals(listOf("s3_2026-1", "s3_2026-2"), dues.map { it.key })
    }

    @Test
    fun salaryDues_onePerSalaryAndRepeatControls() {
        val now = millis(2026, Calendar.FEBRUARY, 5)
        val salaries = listOf(
            RequestEngine.SalaryStamp("2026-01-01 12:00", RequestEngine.parse("2026-01-01 12:00")),
            RequestEngine.SalaryStamp("2026-02-01 12:00", RequestEngine.parse("2026-02-01 12:00")),
            RequestEngine.SalaryStamp("2026-03-01 12:00", RequestEngine.parse("2026-03-01 12:00"))
        )
        val item = SchedItem(id = "s4", text = "راتب", mode = 0, repeat = true)
        val dues = RequestEngine.salaryDues(item, salaries, now, emptySet())
        assertEquals(2, dues.size)
        assertEquals("s4_2026-1_2026-01-01 12:00", dues[0].key)
        assertTrue(dues[0].period.startsWith("مرتب"))

        // مرة واحدة فقط
        val once = item.copy(repeat = false)
        assertEquals(1, RequestEngine.salaryDues(once, salaries, now, emptySet()).size)

        // بعد تعليم أول شهر كمنفذ
        val afterDismiss = RequestEngine.salaryDues(item, salaries, now, setOf("s4_2026-1_2026-01-01 12:00"))
        assertEquals(1, afterDismiss.size)
        assertEquals("s4_2026-2_2026-02-01 12:00", afterDismiss[0].key)

        // مرة واحدة وبعد ما اتعلمت خلاص ما ترجعش
        assertTrue(RequestEngine.salaryDues(once, salaries, now, setOf("s4_2026-1_2026-01-01 12:00")).isEmpty())
    }

    @Test
    fun due_skipsDisabledAndSortsByStamp() {
        val now = millis(2026, Calendar.FEBRUARY, 10)
        val salaries = listOf(
            RequestEngine.SalaryStamp("2026-01-01 12:00", RequestEngine.parse("2026-01-01 12:00"))
        )
        val items = listOf(
            SchedItem(id = "a", text = "راتب", mode = 0, repeat = true, enabled = false),
            SchedItem(id = "b", text = "فاتورة", mode = 1, dt = "2026-02-05 12:00"),
            SchedItem(id = "c", text = "ايجار", mode = 1, dt = "2026-01-15 12:00"),
            SchedItem(id = "d", text = " ", mode = 1, dt = "2026-01-15 12:00")
        )
        val dues = RequestEngine.due(items, salaries, now, emptySet())
        assertEquals(listOf("c_once", "b_once"), dues.map { it.key })
    }
}
