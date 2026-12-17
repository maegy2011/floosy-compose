package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.RequestMin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeEngineTest {

    // ─── عدد الجديد منذ آخر مشاهدة ───

    @Test
    fun newCount_countsOnlyStampsNewerThanSeen() {
        val stamps = listOf(100L, 200L, 300L, 150L)
        assertEquals(2, BadgeEngine.newCount(stamps, 150L))
        assertEquals(4, BadgeEngine.newCount(stamps, 0L))
        assertEquals(0, BadgeEngine.newCount(stamps, 300L))
        assertEquals(0, BadgeEngine.newCount(emptyList(), 0L))
    }

    // ─── تنبيه الحد الأدنى ───

    @Test
    fun minShouldShow_requiresPositiveThreshold() {
        assertFalse(BadgeEngine.minShouldShow(0.0, false, 0L, 1000L))
        assertFalse(BadgeEngine.minShouldShow(-5.0, false, 0L, 1000L))
        assertTrue(BadgeEngine.minShouldShow(100.0, false, 0L, 1000L))
    }

    @Test
    fun minShouldShow_hiddenWhenDismissedOrSnoozed() {
        assertFalse(BadgeEngine.minShouldShow(100.0, true, 0L, 1000L))
        assertFalse(BadgeEngine.minShouldShow(100.0, false, 2000L, 1000L))
        assertTrue(BadgeEngine.minShouldShow(100.0, false, 1000L, 1000L))
        assertTrue(BadgeEngine.minShouldShow(100.0, false, 500L, 1000L))
    }

    @Test
    fun minShouldShow_acceptsRequestMinModel() {
        assertFalse(BadgeEngine.minShouldShow(null, 1000L))
        assertTrue(BadgeEngine.minShouldShow(RequestMin(threshold = 50.0), 1000L))
        assertFalse(BadgeEngine.minShouldShow(RequestMin(threshold = 50.0, hasDismissed = true), 1000L))
        assertFalse(
            BadgeEngine.minShouldShow(
                RequestMin(threshold = 50.0, snoozedUntil = 5000L),
                1000L
            )
        )
        assertFalse(BadgeEngine.minShouldShow(RequestMin(threshold = 0.0), 1000L))
    }

    // ─── الإجمالي والشارة ───

    @Test
    fun total_addsAlertsDueAndMinFlag() {
        assertEquals(0, BadgeEngine.total(0, 0, false))
        assertEquals(1, BadgeEngine.total(0, 0, true))
        assertEquals(3, BadgeEngine.total(1, 1, true))
        assertEquals(5, BadgeEngine.total(2, 3, false))
        assertEquals(3, BadgeEngine.total(-4, 3, false))
        assertEquals(0, BadgeEngine.total(-1, -2, false))
    }

    @Test
    fun count_combinesNewStampsDueAndMin() {
        val stamps = listOf(100L, 250L, 400L)
        // 2 جديدة (250، 400) + بندين مستحقين + حد أدنى = 5
        assertEquals(5, BadgeEngine.count(stamps, 200L, 2, true))
        // لا جديد ولا مستحق ولا حد أدنى = 0
        assertEquals(0, BadgeEngine.count(stamps, 400L, 0, false))
        // جديد فقط
        assertEquals(3, BadgeEngine.count(stamps, 0L, 0, false))
    }
}
