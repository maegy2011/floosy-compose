package com.amr.floosy.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpLineEngineTest {

    @Test
    fun opKey_matchesLegacyFormat() {
        assertEquals(
            "2026-12-17 10:30|100.00|ت مدفوع مقدما",
            OpLineEngine.opKey("2026-12-17 10:30", 100.0, "ت مدفوع مقدما")
        )
    }

    @Test
    fun opKey_usesEnglishDecimalAndSign() {
        assertEquals("2026-12-17 10:30|-50.50|sms", OpLineEngine.opKey("2026-12-17 10:30", -50.5, "sms"))
        assertEquals("2026-12-17 10:30|0.00|sms", OpLineEngine.opKey("2026-12-17 10:30", 0.0, "sms"))
        assertEquals("2026-12-17 10:30|1234.56|sms", OpLineEngine.opKey("2026-12-17 10:30", 1234.56, "sms"))
    }

    @Test
    fun opKey_handlesNullsLikeLegacy() {
        assertEquals("||0.00|", OpLineEngine.opKey(null, 0.0, null))
        assertEquals("|25.00|", OpLineEngine.opKey(null, 25.0, null))
        assertEquals("2026-12-17||12.00|", OpLineEngine.opKey("2026-12-17", 12.0, ""))
    }

    @Test
    fun opKey_differentAmountsProduceDifferentKeys() {
        val a = OpLineEngine.opKey("2026-12-17 10:30", 100.0, "sms")
        val b = OpLineEngine.opKey("2026-12-17 10:30", 100.01, "sms")
        assertTrue(a != b)
    }

    @Test
    fun compositeIds_joinOwnerAndKey() {
        assertEquals("card1|2026-12-17 10:30|100.00|sms", OpLineEngine.modeId("card1", "2026-12-17 10:30|100.00|sms"))
        assertEquals("card1|k", OpLineEngine.monthId("card1", "k"))
        assertEquals("bank|k", OpLineEngine.compositeId("bank", "k"))
    }

    @Test
    fun modeHelpers_followLegacySemantics() {
        assertTrue(OpLineEngine.isCounted(OpLineEngine.MODE_NORMAL))
        assertFalse(OpLineEngine.isCounted(OpLineEngine.MODE_VIEW_ONLY))
        assertFalse(OpLineEngine.isCounted(OpLineEngine.MODE_HIDDEN))

        assertFalse(OpLineEngine.isHidden(OpLineEngine.MODE_NORMAL))
        assertFalse(OpLineEngine.isHidden(OpLineEngine.MODE_VIEW_ONLY))
        assertTrue(OpLineEngine.isHidden(OpLineEngine.MODE_HIDDEN))

        assertTrue(OpLineEngine.isVisible(OpLineEngine.MODE_NORMAL))
        assertTrue(OpLineEngine.isVisible(OpLineEngine.MODE_VIEW_ONLY))
        assertFalse(OpLineEngine.isVisible(OpLineEngine.MODE_HIDDEN))

        assertTrue(OpLineEngine.isViewOnly(OpLineEngine.MODE_VIEW_ONLY))
        assertFalse(OpLineEngine.isViewOnly(OpLineEngine.MODE_NORMAL))
    }

    @Test
    fun modeOptions_containsThreeModesInOrder() {
        assertEquals(3, OpLineEngine.MODE_OPTIONS.size)
        assertEquals(OpLineEngine.MODE_NORMAL, OpLineEngine.MODE_OPTIONS[0].first)
        assertEquals(OpLineEngine.MODE_VIEW_ONLY, OpLineEngine.MODE_OPTIONS[1].first)
        assertEquals(OpLineEngine.MODE_HIDDEN, OpLineEngine.MODE_OPTIONS[2].first)
        assertEquals("عرض واحتساب", OpLineEngine.modeLabel(OpLineEngine.MODE_NORMAL))
        assertEquals("عرض بدون احتساب", OpLineEngine.modeLabel(OpLineEngine.MODE_VIEW_ONLY))
        assertEquals("إخفاء", OpLineEngine.modeLabel(OpLineEngine.MODE_HIDDEN))
    }

    @Test
    fun monthOf_readsFirstSevenChars() {
        assertEquals("2026-12", OpLineEngine.monthOf("2026-12-17 10:30"))
        assertEquals("2026-12", OpLineEngine.monthOf("2026-12-01"))
        assertEquals("", OpLineEngine.monthOf("2026-1"))
        assertEquals("", OpLineEngine.monthOf(""))
        assertEquals("", OpLineEngine.monthOf(null))
    }

    @Test
    fun effectiveMonth_prefersOverride() {
        assertEquals("2027-01", OpLineEngine.effectiveMonth("2026-12-17 10:30", "2027-01"))
        assertEquals("2026-12", OpLineEngine.effectiveMonth("2026-12-17 10:30", null))
        assertEquals("2026-12", OpLineEngine.effectiveMonth("2026-12-17 10:30", ""))
        assertEquals("2026-12", OpLineEngine.effectiveMonth("2026-12-17 10:30", "  "))
        assertEquals("", OpLineEngine.effectiveMonth(null, null))
    }

    @Test
    fun shiftMonth_movesAcrossYearBoundaries() {
        assertEquals("2025-12", OpLineEngine.shiftMonth("2026-01", -1))
        assertEquals("2027-01", OpLineEngine.shiftMonth("2026-12", 1))
        assertEquals("2026-03", OpLineEngine.shiftMonth("2026-01", 2))
        assertEquals("2025-10", OpLineEngine.shiftMonth("2026-01", -3))
        assertEquals("2028-02", OpLineEngine.shiftMonth("2026-12", 14))
        assertEquals("2023-10", OpLineEngine.shiftMonth("2026-01", -27))
        assertEquals("2026-12", OpLineEngine.shiftMonth("2026-12", 0))
    }

    @Test
    fun shiftMonth_keepsInvalidInputAsIs() {
        assertEquals("bad", OpLineEngine.shiftMonth("bad", 1))
        assertEquals("", OpLineEngine.shiftMonth("", 1))
        assertEquals("", OpLineEngine.shiftMonth(null, 1))
    }

    @Test
    fun shiftMonth_thenShiftBack_restoresMonth() {
        val original = "2026-12"
        val moved = OpLineEngine.shiftMonth(original, 1)
        assertEquals("2027-01", moved)
        assertEquals(original, OpLineEngine.shiftMonth(moved, -1))
    }
}
