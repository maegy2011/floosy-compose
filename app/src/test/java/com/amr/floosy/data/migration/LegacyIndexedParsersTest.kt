package com.amr.floosy.data.migration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** اختبارات محلّلات المخازن المفهرسة القديمة (JVM نقية بلا Android). */
class LegacyIndexedParsersTest {

    private fun bits(v: Double): Long = java.lang.Double.doubleToLongBits(v)

    // ─── bank_cards ───

    @Test
    fun `parseBankCards reads indexed layout with longBits double`() {
        val map = mapOf<String, Any?>(
            "n" to 2,
            "id_0" to "c1",
            "bk_0" to "ahli",
            "im_0" to "/img/c1.png",
            "name_0" to "الأهلي",
            "acc_0" to "12345678",
            "type_0" to "حساب Visa",
            "msg_0" to "رسالة",
            "bal_0" to bits(1500.75),
            "ps_0" to 1700000000000L,
            "pb_0" to bits(200.5),
            "id_1" to "c2",
            "name_1" to "الثاني",
            "acc_1" to "9999",
            "type_1" to "حساب Debit",
            "msg_1" to "",
            "bal_1" to bits(-50.0),
            "ps_1" to 0L,
            "pb_1" to bits(0.0)
        )
        val cards = LegacyIndexedParsers.parseBankCards(map)
        assertEquals(2, cards.size)
        val c = cards[0]
        assertEquals("c1", c.id)
        assertEquals("ahli", c.bankId)
        assertEquals("/img/c1.png", c.image)
        assertEquals("الأهلي", c.name)
        assertEquals("12345678", c.accountNo)
        assertEquals("حساب Visa", c.accountType)
        assertEquals("رسالة", c.message)
        assertEquals(1500.75, c.balance, 0.0)
        assertEquals(1700000000000L, c.periodStart)
        assertEquals(200.5, c.periodBalance, 0.0)
        assertEquals(-50.0, cards[1].balance, 0.0)
    }

    @Test
    fun `parseBankCards empty when n missing`() {
        assertTrue(LegacyIndexedParsers.parseBankCards(emptyMap()).isEmpty())
    }

    // ─── mov_ ───

    @Test
    fun `parseBankMovements reads a_i bits and strings`() {
        val map = mapOf<String, Any?>(
            "n" to 2,
            "a_0" to bits(-25.5),
            "ac_0" to "1234",
            "t_0" to "يدوي",
            "d_0" to "2026-01-02 10:30",
            "s_0" to 1000L,
            "pu_0" to "قهوة",
            "a_1" to bits(100.0),
            "ac_1" to "1234",
            "t_1" to "قسط",
            "d_1" to "2026-02-01 12:00",
            "s_1" to 2000L,
            "pu_1" to ""
        )
        val moves = LegacyIndexedParsers.parseBankMovements(map, "c1")
        assertEquals(2, moves.size)
        assertEquals("c1", moves[0].cardId)
        assertEquals(-25.5, moves[0].amount, 0.0)
        assertEquals("يدوي", moves[0].type)
        assertEquals(1000L, moves[0].stamp)
        assertEquals("قهوة", moves[0].purpose)
        assertEquals("قسط", moves[1].type)
    }

    // ─── ins_ / insp_ ───

    @Test
    fun `parseInstallmentPlans reads indexed plan fields`() {
        val map = mapOf<String, Any?>(
            "n" to 1,
            "id_0" to "q1",
            "nm_0" to "لابتوب",
            "ac_0" to "1234",
            "am_0" to bits(1200.0),
            "c_0" to 12,
            "fd_0" to "2026-01-01",
            "dd_0" to 5,
            "k_0" to "متناقص",
            "r_0" to bits(2.5),
            "p_0" to 3,
            "dm_0" to "مرتب"
        )
        val plans = LegacyIndexedParsers.parseInstallmentPlans(map, "c1")
        assertEquals(1, plans.size)
        val p = plans[0]
        assertEquals("q1", p.id)
        assertEquals("c1", p.cardId)
        assertEquals("لابتوب", p.name)
        assertEquals(1200.0, p.amount, 0.0)
        assertEquals(12, p.count)
        assertEquals("2026-01-01", p.firstDate)
        assertEquals(5, p.dueDay)
        assertEquals("متناقص", p.kind)
        assertEquals(2.5, p.rate, 0.0)
        assertEquals(3, p.posted)
        assertEquals("مرتب", p.dueMode)
    }

    @Test
    fun `parseInstallmentPosted assigns seq and deterministic ids per plan`() {
        val map = mapOf<String, Any?>(
            "n" to 3,
            "pid_0" to "q1",
            "lb_0" to "قسط 1",
            "nm_0" to "لابتوب",
            "am_0" to bits(100.0),
            "dt_0" to "2026-01-05 12:00",
            "st_0" to 111L,
            "pid_1" to "q2",
            "am_1" to bits(50.0),
            "dt_1" to "2026-01-06 12:00",
            "st_1" to 222L,
            "pid_2" to "q1",
            "am_2" to bits(100.0),
            "dt_2" to "2026-02-05 12:00",
            "st_2" to 333L
        )
        val rows = LegacyIndexedParsers.parseInstallmentPosted(map, "c1")
        assertEquals(3, rows.size)
        assertEquals("q1#1", rows[0].id)
        assertEquals(1, rows[0].seq)
        assertEquals("q2#1", rows[1].id)
        assertEquals("q1#2", rows[2].id)
        assertEquals(2, rows[2].seq)
        assertEquals("c1", rows[0].cardId)
        assertEquals(100.0, rows[0].amount, 0.0)
        assertEquals(111L, rows[0].stamp)
    }

    // ─── cnsal_main / cnmn_ ───

    @Test
    fun `parseSalaryPosts reads indexed cnsal_main`() {
        val map = mapOf<String, Any?>(
            "n" to 2,
            "a_0" to bits(7500.0),
            "d_0" to "05-01-2026 12:00",
            "a_1" to bits(8000.0),
            "d_1" to "05-02-2026 12:00",
            "migrated" to true
        )
        val posts = LegacyIndexedParsers.parseSalaryPosts(map)
        assertEquals(2, posts.size)
        assertEquals(7500.0, posts[0].amount, 0.0)
        assertEquals("05-01-2026 12:00", posts[0].dateTime)
        assertEquals(8000.0, posts[1].amount, 0.0)
    }

    @Test
    fun `parseCentralManuals reads cnmn and normalizes dd-MM-yyyy date`() {
        val map = mapOf<String, Any?>(
            "n" to 1,
            "a_0" to bits(-300.0),
            "d_0" to "01-02-2026 10:15",
            "s_0" to 555L,
            "p_0" to "سحب"
        )
        val rows = LegacyIndexedParsers.parseCentralManuals(map, "C_main")
        assertEquals(1, rows.size)
        assertEquals("C_main", rows[0].centralCardId)
        assertEquals(-300.0, rows[0].amount, 0.0)
        assertEquals("2026-02-01 10:15", rows[0].dateTime)
        assertEquals(555L, rows[0].stamp)
        assertEquals("سحب", rows[0].purpose)
    }

    // ─── trf_ / adm_ ───

    @Test
    fun `parseTransferFees reads m and v per rule`() {
        val map = mapOf<String, Any?>(
            "m_r1" to 1,
            "v_r1" to bits(10.0),
            "m_r2" to 2,
            "v_r2" to bits(1.5)
        )
        val fees = LegacyIndexedParsers.parseTransferFees(map, "c1")
        assertEquals(2, fees.size)
        assertEquals("c1", fees[0].bankId)
        assertEquals("r1", fees[0].targetKey)
        assertEquals(1, fees[0].mode)
        assertEquals(10.0, fees[0].value, 0.0)
        assertEquals("r2", fees[1].targetKey)
        assertEquals(2, fees[1].mode)
        assertEquals(1.5, fees[1].value, 0.0)
    }

    @Test
    fun `parseAdminFee reads amt mode hist`() {
        val map = mapOf<String, Any?>(
            "amt" to bits(25.0),
            "mode" to 1,
            "hist" to "2026-1=25.0"
        )
        val fee = LegacyIndexedParsers.parseAdminFee(map, "c1")
        assertNotNull(fee)
        assertEquals("c1", fee!!.cardId)
        assertEquals(25.0, fee.amount, 0.0)
        assertEquals(1, fee.mode)
        assertEquals("2026-1=25.0", fee.history)
        assertNull(LegacyIndexedParsers.parseAdminFee(emptyMap(), "c1"))
    }

    // ─── الافتتاحي ───

    @Test
    fun `parseOpening reads start open bits and skips empty`() {
        val map = mapOf<String, Any?>(
            "start" to 1700000000000L,
            "open" to bits(250.25),
            "savedAt" to 1700000001000L
        )
        val open = LegacyIndexedParsers.parseOpening(map, "central")
        assertNotNull(open)
        assertEquals("central", open!!.scope)
        assertEquals(1700000000000L, open.start)
        assertEquals(250.25, open.balance, 0.0)
        assertNull(LegacyIndexedParsers.parseOpening(emptyMap(), "central"))
        val startOnly = LegacyIndexedParsers.parseOpening(mapOf("start" to 123L), "c1")
        assertEquals(123L, startOnly!!.start)
        assertEquals(0.0, startOnly.balance, 0.0)
    }

    // ─── opmode / opmonth ───

    @Test
    fun `parseOpModes builds composite id per bank`() {
        val map = mapOf<String, Any?>(
            "2026-01-01 10:00|100.00|يدوي" to 2,
            "2026-01-02 10:00|50.00|قسط" to 1
        )
        val modes = LegacyIndexedParsers.parseOpModes(map, "bank1")
        assertEquals(2, modes.size)
        val m = modes.first { it.mode == 2 }
        assertEquals("bank1|2026-01-01 10:00|100.00|يدوي", m.id)
        assertEquals("bank1", m.bank)
        assertEquals("2026-01-01 10:00|100.00|يدوي", m.opKey)
    }

    @Test
    fun `parseOpMonths builds composite id and skips blanks`() {
        val map = mapOf<String, Any?>(
            "op1" to "2026-03",
            "op2" to ""
        )
        val months = LegacyIndexedParsers.parseOpMonths(map, "card1")
        assertEquals(1, months.size)
        assertEquals("card1|op1", months[0].id)
        assertEquals("card1", months[0].cardId)
        assertEquals("op1", months[0].opKey)
        assertEquals("2026-03", months[0].month)
    }

    // ─── home_grid ───

    @Test
    fun `parseHomeTiles reads order title ref lock`() {
        val map = mapOf<String, Any?>(
            "n" to 2,
            "id_0" to "fix_alahli",
            "type_0" to 0,
            "icon_0" to 2131165260,
            "title_0" to "الأهلي",
            "ref_0" to "ahli",
            "lock_0" to false,
            "id_1" to "fix_request",
            "type_1" to 1,
            "title_1" to "ريكوست",
            "ref_1" to "",
            "lock_1" to true
        )
        val tiles = LegacyIndexedParsers.parseHomeTiles(map)
        assertEquals(2, tiles.size)
        assertEquals("fix_alahli", tiles[0].id)
        assertEquals(0, tiles[0].type)
        assertEquals("الأهلي", tiles[0].title)
        assertEquals("ahli", tiles[0].refId)
        assertEquals(0, tiles[0].position)
        assertEquals(false, tiles[0].locked)
        assertEquals("fix_request", tiles[1].id)
        assertEquals(1, tiles[1].position)
        assertEquals(true, tiles[1].locked)
        assertEquals(0, tiles[0].iconRes)
    }

    // ─── bank_tiles ───

    @Test
    fun `parseBankTiles reads cards and legacy pairs`() {
        val map = mapOf<String, Any?>(
            "n" to 2,
            "id_0" to "bk1",
            "nm_0" to "بنك",
            "ac_0" to "1234",
            "ic_0" to "/ic.png",
            "cd_0" to "/cd.png",
            "cds_0" to "/a.png|/b.png",
            "pa_0" to "[{\"n\":\"1234\",\"p\":\"/a.png\"},{\"n\":\"\",\"p\":\"/b.png\"}]",
            "id_1" to "bk2",
            "nm_1" to "ثاني",
            "ac_1" to "5678",
            "ic_1" to "",
            "cd_1" to "/x.png",
            "cds_1" to "",
            "pa_1" to "5678|/x.png|||/z.png"
        )
        val tiles = LegacyIndexedParsers.parseBankTiles(map)
        assertEquals(2, tiles.size)
        val t0 = tiles[0]
        assertEquals("bk1", t0.id)
        assertEquals("بنك", t0.name)
        assertEquals("1234", t0.account4)
        assertEquals("/ic.png", t0.iconPath)
        assertEquals("/cd.png", t0.cardPath)
        assertEquals(listOf("/a.png", "/b.png"), t0.cards)
        assertEquals(2, t0.accounts.size)
        assertEquals("1234", t0.accounts[0].accountNo)
        assertEquals("/a.png", t0.accounts[0].imagePath)
        assertEquals("/b.png", t0.accounts[1].imagePath)
        val t1 = tiles[1]
        assertEquals(2, t1.accounts.size)
        assertEquals("5678", t1.accounts[0].accountNo)
        assertEquals("/x.png", t1.accounts[0].imagePath)
        assertEquals("/z.png", t1.accounts[1].imagePath)
    }

    // ─── page_colors_v1 / card_texts ───

    @Test
    fun `parsePageColorsJson maps hd keys`() {
        val map = mapOf<String, Any?>(
            "hd_ahli" to "#0F4C75",
            "hd_central" to "#135272"
        )
        val json = LegacyIndexedParsers.parsePageColorsJson(map)
        assertTrue(json.contains("\"ahli\":\"#0F4C75\""))
        assertTrue(json.contains("\"central\":\"#135272\""))
        assertEquals("", LegacyIndexedParsers.parsePageColorsJson(mapOf("x" to "y")))
    }

    @Test
    fun `parseCardTexts reads b_ path balances`() {
        val map = mapOf<String, Any?>(
            "b_c1" to "123.45",
            "b_central" to "-50.0",
            "b_bad" to "abc"
        )
        val rows = LegacyIndexedParsers.parseCardTexts(map)
        assertEquals(2, rows.size)
        assertEquals("c1", rows[0].id)
        assertEquals(123.45, rows[0].balance, 0.0)
        assertEquals("central", rows[1].id)
        assertEquals(-50.0, rows[1].balance, 0.0)
    }

    // ─── req_min ───

    @Test
    fun `parseRequestMin reads th dis snoozedUntil`() {
        val map = mapOf<String, Any?>(
            "th" to bits(500.0),
            "dis" to bits(450.0),
            "snoozedUntil" to 9999L
        )
        val min = LegacyIndexedParsers.parseRequestMin(map)
        assertNotNull(min)
        assertEquals(500.0, min!!.threshold, 0.0)
        assertEquals(450.0, min.dismissed, 0.0)
        assertTrue(min.hasDismissed)
        assertEquals(9999L, min.snoozedUntil)
        assertNull(LegacyIndexedParsers.parseRequestMin(emptyMap()))
    }

    // ─── central_one ───

    @Test
    fun `parseCentralSalary notes and posts normalize dates`() {
        val map = mapOf<String, Any?>(
            "d_2026_0" to "05-01",
            "a_2026_0" to "7500",
            "n_2026_0" to "ملاحظة يناير",
            "d_2026_2" to "05-03-2026 09:30",
            "a_2026_2" to "8000.5",
            "n_2026_2" to "",
            "done_2026-01" to "1"
        )
        val notes = LegacyIndexedParsers.parseCentralSalaryNotes(map)
        assertEquals(1, notes.size)
        assertEquals("2026-01", notes[0].key)
        assertEquals(2026, notes[0].year)
        assertEquals(0, notes[0].month)
        assertEquals("ملاحظة يناير", notes[0].note)

        val posts = LegacyIndexedParsers.parseCentralSalaryPosts(map)
        assertEquals(2, posts.size)
        assertEquals(7500.0, posts[0].amount, 0.0)
        assertEquals("2026-01-05 12:00", posts[0].dateTime)
        assertEquals(8000.5, posts[1].amount, 0.0)
        assertEquals("2026-03-05 09:30", posts[1].dateTime)
    }

    // ─── visa_month summaries ───

    @Test
    fun `parseVisaMonthSummaries reads debt dstamp sum`() {
        val map = mapOf<String, Any?>(
            "2026-01|dstamp" to 1234L,
            "2026-01|debt" to bits(999.5),
            "2026-01|sum" to 150.0f,
            "2026-01|ops" to "[]",
            "2026-02|sum" to 20.0f
        )
        val rows = LegacyIndexedParsers.parseVisaMonthSummaries(map)
        assertEquals(2, rows.size)
        assertEquals("2026-01", rows[0].monthKey)
        assertEquals(1234L, rows[0].debitStamp)
        assertEquals(999.5, rows[0].debt, 0.0)
        assertEquals(150.0, rows[0].sum, 0.1)
        assertTrue(rows[1].debt.isNaN())
        assertEquals(20.0, rows[1].sum, 0.1)
    }
}
