package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.SchedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SchedNotifyEngineTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    private fun stamp(dt: String): RequestEngine.SalaryStamp =
        RequestEngine.SalaryStamp(dt, RequestEngine.parse(dt))

    @Test
    fun dismissKey_prefixesWithSchedDone() {
        assertEquals("sched_done:s1_once", SchedNotifyEngine.dismissKey("s1_once"))
        assertEquals(
            "sched_done:s1_2026-1",
            SchedNotifyEngine.dismissKey("s1_2026-1")
        )
    }

    @Test
    fun bareKeys_stripsPrefixAndKeepsBareKeys() {
        val bare = SchedNotifyEngine.bareKeys(
            listOf("sched_done:s1_once", "s2_2026-1", "sched_done:s3_2026-2")
        )
        assertEquals(setOf("s1_once", "s2_2026-1", "s3_2026-2"), bare)
    }

    @Test
    fun due_onceRespectsDoneKeysWithAndWithoutPrefix() {
        val now = millis(2026, Calendar.FEBRUARY, 1)
        val items = listOf(
            SchedItem(id = "s1", text = "قسط", mode = 1, dt = "2026-01-10 12:00")
        )
        // مفتاح مختوم
        assertTrue(SchedNotifyEngine.due(items, emptyList(), now, setOf("sched_done:s1_once")).isEmpty())
        // مفتاح عارٍ
        assertTrue(SchedNotifyEngine.due(items, emptyList(), now, setOf("s1_once")).isEmpty())
        // غير منفذ → مستحق
        val dues = SchedNotifyEngine.due(items, emptyList(), now, emptySet())
        assertEquals(1, dues.size)
        assertEquals("s1_once", dues[0].key)
    }

    @Test
    fun due_repeatMonthlyIsDuePerMonthUntilDone() {
        val now = millis(2026, Calendar.MARCH, 15)
        val items = listOf(
            SchedItem(id = "s2", text = "ايجار", mode = 1, dt = "2026-01-10 12:00", repeat = true)
        )
        val dues = SchedNotifyEngine.due(items, emptyList(), now, emptySet())
        assertEquals(listOf("s2_2026-1", "s2_2026-2", "s2_2026-3"), dues.map { it.key })

        val afterDone = SchedNotifyEngine.due(
            items, emptyList(), now,
            setOf("sched_done:s2_2026-2")
        )
        assertEquals(listOf("s2_2026-1", "s2_2026-3"), afterDone.map { it.key })
    }

    @Test
    fun due_salaryItemUsesSalaryStamps() {
        val now = millis(2026, Calendar.FEBRUARY, 5)
        val items = listOf(
            SchedItem(id = "s4", text = "راتب", mode = 0, repeat = true)
        )
        val salaries = listOf(
            stamp("2026-01-01 12:00"),
            stamp("2026-02-01 12:00"),
            stamp("2026-03-01 12:00")
        )
        val dues = SchedNotifyEngine.due(items, salaries, now, emptySet())
        assertEquals(2, dues.size)
        assertEquals("s4_2026-1_2026-01-01 12:00", dues[0].key)
        assertEquals(
            listOf("s4_2026-2_2026-02-01 12:00"),
            SchedNotifyEngine.due(
                items, salaries, now,
                setOf("sched_done:s4_2026-1_2026-01-01 12:00")
            ).map { it.key }
        )
    }

    @Test
    fun dueKeys_returnsDistinctItemsForDueEntries() {
        val now = millis(2026, Calendar.MARCH, 15)
        val items = listOf(
            SchedItem(id = "s2", text = "ايجار", mode = 1, dt = "2026-01-10 12:00", repeat = true),
            SchedItem(id = "s5", text = "فاتورة", mode = 1, dt = "2026-04-01 12:00"),
            SchedItem(id = "s6", text = "معطل", mode = 1, dt = "2026-01-01 12:00", enabled = false),
            SchedItem(id = "s7", text = " ", mode = 1, dt = "2026-01-01 12:00")
        )
        val dueItems = SchedNotifyEngine.dueKeys(items, now, emptySet())
        assertEquals(listOf("s2"), dueItems.map { it.id })

        // بعد تنفيذ كل أشهر s2 لا شيء مستحق
        val allDone = setOf(
            "sched_done:s2_2026-1", "sched_done:s2_2026-2", "sched_done:s2_2026-3"
        )
        assertTrue(SchedNotifyEngine.dueKeys(items, now, allDone).isEmpty())
    }

    @Test
    fun dueKeys_disambiguatesPrefixCollisionIds() {
        val now = millis(2026, Calendar.FEBRUARY, 1)
        val items = listOf(
            SchedItem(id = "s", text = "عام", mode = 1, dt = "2026-01-05 12:00", enabled = false),
            SchedItem(id = "s1", text = "محدد", mode = 1, dt = "2026-01-05 12:00")
        )
        val dueItems = SchedNotifyEngine.dueKeys(items, now, emptySet())
        assertEquals(listOf("s1"), dueItems.map { it.id })
    }

    @Test
    fun shouldNotifyToday_allowsFirstAndNextDayOnly() {
        val yesterday = millis(2026, Calendar.FEBRUARY, 9, 23, 59)
        val today = millis(2026, Calendar.FEBRUARY, 10, 0, 1)
        val sameDayLater = millis(2026, Calendar.FEBRUARY, 10, 23, 0)

        assertTrue(SchedNotifyEngine.shouldNotifyToday(0L, today))
        assertTrue(SchedNotifyEngine.shouldNotifyToday(yesterday, today))
        assertFalse(SchedNotifyEngine.shouldNotifyToday(today, sameDayLater))
        assertFalse(SchedNotifyEngine.shouldNotifyToday(today, today))
    }

    @Test
    fun requestCount_addsSchedAndMinBalance() {
        assertEquals(0, SchedNotifyEngine.requestCount(0, false))
        assertEquals(1, SchedNotifyEngine.requestCount(0, true))
        assertEquals(3, SchedNotifyEngine.requestCount(2, true))
        assertEquals(2, SchedNotifyEngine.requestCount(2, false))
        assertEquals(1, SchedNotifyEngine.requestCount(-5, true))
    }
}
