package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BankAhliEngineTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 12): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(year, month, day, hour, 0, 0)
        return c.timeInMillis
    }

    private fun rule(id: String = "r1", text: String, kind: String = "خصم") =
        SmsRule(id = id, cardId = "c1", text = text, kind = kind)

    // ─── normalizeDigits / ruleKeys ───

    @Test
    fun `normalizeDigits converts arabic and persian digits and separators`() {
        assertEquals("123.45,6", BankAhliEngine.normalizeDigits("١٢٣٫٤٥,٦"))
        assertEquals("0123456789", BankAhliEngine.normalizeDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("abc 123", BankAhliEngine.normalizeDigits("abc ١٢٣"))
        assertEquals("", BankAhliEngine.normalizeDigits(null))
    }

    @Test
    fun `ruleKeys drops numbers and currency units and dedupes`() {
        val keys = BankAhliEngine.ruleKeys("تم خصم 500 جنيه من حسابك، تم")
        assertEquals(listOf("تم", "خصم", "من", "حسابك"), keys)
        assertTrue(BankAhliEngine.ruleKeys(null).isEmpty())
        assertTrue(BankAhliEngine.ruleKeys("100 200 جنيه EGP").isEmpty())
    }

    // ─── matchRule ───

    @Test
    fun `matchRule hash template requires parts in order`() {
        val rules = listOf(rule(text = "تم خصم # من حسابك"))
        assertNotNull(BankAhliEngine.matchRule(rules, "تم خصم 500 جنيه من حسابك رقم 1234"))
        assertNull(BankAhliEngine.matchRule(rules, "من حسابك تم خصم 500 جنيه"))
        assertNull(BankAhliEngine.matchRule(rules, "تم خصم 500 جنيه"))
    }

    @Test
    fun `matchRule plain template requires all keys present`() {
        val rules = listOf(rule(id = "r2", text = "رسالة إيداع", kind = "إضافة"))
        val hit = BankAhliEngine.matchRule(rules, "رسالة إيداع بمبلغ 100 جنيه")
        assertNotNull(hit)
        assertEquals("r2", hit?.id)
        assertNull(BankAhliEngine.matchRule(rules, "رسالة خصم"))
    }

    @Test
    fun `matchRule prepaid requires rule account number to appear in body`() {
        val rules = listOf(rule(text = "خصم 1234", kind = "خصم"))
        assertNull(BankAhliEngine.matchRule(rules, "خصم من حساب 9999", prepaid = true))
        assertNotNull(BankAhliEngine.matchRule(rules, "خصم من حساب 1234", prepaid = true))
        // بدون وضع المدفوع مقدمًا الرقم مش شرط
        assertNotNull(BankAhliEngine.matchRule(rules, "خصم من حساب 9999", prepaid = false))
    }

    // ─── parseAvail / parseTransfer ───

    @Test
    fun `parseAvail reads available balance`() {
        assertEquals(1250.5, BankAhliEngine.parseAvail("المتاح: 1,250.50 جنيه") ?: -1.0, 0.001)
        assertEquals(800.0, BankAhliEngine.parseAvail("الرصيد المتاح ٨٠٠ جنيه") ?: -1.0, 0.001)
        assertNull(BankAhliEngine.parseAvail("رسالة بدون رقم متاح"))
    }

    @Test
    fun `parseTransfer extracts amount account and sign`() {
        val sub = BankAhliEngine.parseTransfer("تم خصم 250.75 جنيه من حسابك")
        assertNotNull(sub)
        assertEquals(250.75, sub!!.amount, 0.001)
        assertTrue(sub.isSub)
        assertFalse(sub.isAdd)
        assertEquals(-250.75, sub.signedAmount, 0.001)

        val add = BankAhliEngine.parseTransfer("تم إيداع 1000 جنيه لحساب 12345678")
        assertNotNull(add)
        assertEquals(1000.0, add!!.amount, 0.001)
        assertTrue(add.isAdd)
        assertFalse(add.isSub)
        assertEquals("12345678", add.account)
        assertEquals(1000.0, add.signedAmount, 0.001)

        val arabic = BankAhliEngine.parseTransfer("تم خصم ٢٥٠ جنيه")
        assertEquals(250.0, arabic!!.amount, 0.001)
        assertTrue(arabic.isSub)
    }

    @Test
    fun `parseTransfer returns null for non transfer sms`() {
        assertNull(BankAhliEngine.parseTransfer("رسالة ترحيبية من البنك"))
        assertNull(BankAhliEngine.parseTransfer("شراء 100 جنيه من متجر"))
        assertNull(BankAhliEngine.parseTransfer(null))
    }

    // ─── buildOps ───

    @Test
    fun `buildOps applies rule kinds and ignores messages before cutoff`() {
        val rules = listOf(
            rule(id = "sub", text = "تم خصم # من حسابك", kind = "خصم"),
            rule(id = "add", text = "تم ايداع # في حسابك", kind = "إضافة")
        )
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم خصم 100 جنيه من حسابك", 1000L),
            BankAhliEngine.MsgData("bank", "تم إيداع 500 جنيه في حسابك", 2000L),
            BankAhliEngine.MsgData("bank", "تم خصم 999 جنيه من حسابك", 100L)
        )
        val res = BankAhliEngine.buildOps(messages, rules, cutoff = 500L, accountType = "حساب Debit")
        assertEquals(2, res.ops.size)
        val sub = res.ops.first { it.stamp == 1000L }
        assertEquals(-100.0, sub.amount, 0.001)
        assertEquals("sub", sub.ruleId)
        assertEquals("sms", sub.type)
        val add = res.ops.first { it.stamp == 2000L }
        assertEquals(500.0, add.amount, 0.001)
        assertEquals("add", add.ruleId)
    }

    @Test
    fun `buildOps marks conflict as error without counting`() {
        val rules = listOf(
            rule(id = "a", text = "تحويل #", kind = "إضافة"),
            rule(id = "b", text = "تحويل #", kind = "خصم")
        )
        val messages = listOf(BankAhliEngine.MsgData("bank", "تم تحويل 100 جنيه", 1000L))
        val res = BankAhliEngine.buildOps(messages, rules, cutoff = 0L, accountType = "حساب Debit")
        assertEquals(1, res.ops.size)
        assertTrue(res.ops[0].error)
        assertEquals(100.0, res.ops[0].amount, 0.001)
    }

    @Test
    fun `buildOps prepaid filters by account number and paid-in-advance words`() {
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم خصم 50 جنيه من حساب 12345678 مدفوع مقدما المتاح: 800", 1000L),
            BankAhliEngine.MsgData("bank", "تم خصم 70 جنيه من حساب 99999999 مدفوع مقدما", 2000L)
        )
        val res = BankAhliEngine.buildOps(
            messages,
            rules = emptyList(),
            cutoff = 0L,
            accountNo = "12345678",
            accountType = "مدفوع مقدما"
        )
        assertEquals(1, res.ops.size)
        assertEquals(-50.0, res.ops[0].amount, 0.001)
        assertEquals(800.0, res.availValue ?: -1.0, 0.001)
    }

    @Test
    fun `buildOps reads debt template and monthly debts for visa`() {
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم خصم 2500 جنيه مديونية", millis(2026, Calendar.FEBRUARY, 10))
        )
        val res = BankAhliEngine.buildOps(
            messages,
            rules = emptyList(),
            cutoff = 0L,
            accountType = "Visa",
            debtTemplate = "خصم # جنيه"
        )
        assertEquals(0, res.ops.size)
        assertEquals(-2500.0, res.debtAmount, 0.001)
        assertEquals(-2500.0, res.debtByMonth["2026-02"] ?: 0.0, 0.001)
        assertEquals(1, res.debtByMonth.size)
    }

    @Test
    fun `latestDebt finds newest debt message`() {
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم خصم 1000 جنيه مديونية", 1000L),
            BankAhliEngine.MsgData("bank", "تم خصم 2000 جنيه مديونية", 2000L)
        )
        val info = BankAhliEngine.latestDebt(messages, "خصم # جنيه")
        assertNotNull(info)
        assertEquals(-2000.0, info!!.amount, 0.001)
        assertEquals(2000L, info.stamp)
    }

    @Test
    fun `debtTemplateKeys handles hash and legacy templates`() {
        assertEquals(listOf("خصم", "جنيه"), BankAhliEngine.debtTemplateKeys("خصم # جنيه"))
        assertEquals(listOf("مديونية", "الحد"), BankAhliEngine.debtTemplateKeys("مديونية 500 الحد"))
        assertTrue(BankAhliEngine.debtTemplateKeys(null).isEmpty())
    }

    // ─── computeTotal ───

    @Test
    fun `computeTotal debit adds sms and fees but not manual without period`() {
        val ops = listOf(
            BankAhliEngine.OpRow(-100.0, type = "sms", dateTime = "2026-01-02 10:00"),
            BankAhliEngine.OpRow(50.0, type = "sms", dateTime = "2026-01-03 10:00"),
            BankAhliEngine.OpRow(-10.0, type = "مصاريف تحويل", dateTime = "2026-01-02 10:00"),
            BankAhliEngine.OpRow(200.0, type = "يدوي", dateTime = "2026-01-04 10:00"),
            BankAhliEngine.OpRow(-999.0, type = "sms", error = true)
        )
        val total = BankAhliEngine.computeTotal(
            prepaid = false, visa = false, ops = ops, base = 1000.0,
            hasPeriod = false, openSetD = false, postedSum = 0.0,
            availValue = null, availStamp = 0L, openTs = 0L
        )
        assertEquals(940.0, total, 0.001)
    }

    @Test
    fun `computeTotal adds posted installments only when no period and no opening`() {
        val total = BankAhliEngine.computeTotal(
            prepaid = false, visa = false, ops = emptyList(), base = 1000.0,
            hasPeriod = false, openSetD = false, postedSum = 300.0,
            availValue = null, availStamp = 0L, openTs = 0L
        )
        assertEquals(1300.0, total, 0.001)

        val withPeriod = BankAhliEngine.computeTotal(
            prepaid = false, visa = false, ops = emptyList(), base = 1000.0,
            hasPeriod = true, openSetD = false, postedSum = 300.0,
            availValue = null, availStamp = 0L, openTs = 0L
        )
        assertEquals(1000.0, withPeriod, 0.001)
    }

    @Test
    fun `computeTotal prefers newer available value for non visa`() {
        val ops = listOf(
            BankAhliEngine.OpRow(200.0, type = "يدوي", dateTime = "2026-01-04 10:00"),
            BankAhliEngine.OpRow(-100.0, type = "sms", dateTime = "2026-01-02 10:00"),
            BankAhliEngine.OpRow(-50.0, type = "ت مدفوع مقدما", dateTime = "2026-01-05 10:00")
        )
        val total = BankAhliEngine.computeTotal(
            prepaid = false, visa = false, ops = ops, base = 1000.0,
            hasPeriod = true, openSetD = false, postedSum = 0.0,
            availValue = 2000.0, availStamp = 500L, openTs = 100L
        )
        assertEquals(2150.0, total, 0.001)

        // الإشارة لـ mode=1 تمنع احتساب «ت مدفوع مقدما»
        val skipped = BankAhliEngine.computeTotal(
            prepaid = false, visa = false, ops = ops, base = 1000.0,
            hasPeriod = true, openSetD = false, postedSum = 0.0,
            availValue = 2000.0, availStamp = 500L, openTs = 100L,
            opMode = { 1 }
        )
        assertEquals(2200.0, skipped, 0.001)
    }

    @Test
    fun `computeTotal prepaid returns base as is`() {
        val total = BankAhliEngine.computeTotal(
            prepaid = true, visa = false, ops = emptyList(), base = 777.0,
            hasPeriod = true, openSetD = false, postedSum = 0.0,
            availValue = 50.0, availStamp = 999L, openTs = 0L
        )
        assertEquals(777.0, total, 0.001)
    }

    // ─── buildCardOps ───

    @Test
    fun `buildCardOps debit adds matched sms to balance`() {
        val card = BankAhliEngine.CardInput(
            cardId = "c1",
            accountNo = "11112222",
            accountType = "حساب Debit",
            balance = 1000.0,
            cutoff = 0L,
            rules = listOf(rule(id = "add", text = "تم ايداع # في حسابك", kind = "إضافة")),
            now = millis(2026, Calendar.JANUARY, 15)
        )
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم إيداع 500 جنيه في حسابك", millis(2026, Calendar.JANUARY, 10))
        )
        val calc = BankAhliEngine.buildCardOps(card, messages)
        assertEquals(1, calc.ops.size)
        assertEquals(500.0, calc.ops[0].amount, 0.001)
        assertEquals(1500.0, calc.total, 0.001)
    }

    @Test
    fun `buildCardOps prepaid computes total from latest available and deposits`() {
        val card = BankAhliEngine.CardInput(
            cardId = "p1",
            accountNo = "12345678",
            accountType = "مدفوع مقدما",
            periodBalance = 1000.0,
            cutoff = 0L,
            now = millis(2026, Calendar.JANUARY, 15)
        )
        val messages = listOf(
            BankAhliEngine.MsgData(
                "bank", "تم خصم 200 جنيه من حساب 12345678 مدفوع مقدما المتاح: 800",
                millis(2026, Calendar.JANUARY, 5)
            ),
            BankAhliEngine.MsgData(
                "bank", "تم إيداع 300 جنيه في حساب 12345678 مدفوع مقدما المتاح: 1300",
                millis(2026, Calendar.JANUARY, 6)
            )
        )
        val calc = BankAhliEngine.buildCardOps(card, messages)
        assertEquals(2, calc.ops.size)
        assertEquals(1100.0, calc.total, 0.001)
        assertEquals(1, calc.deposits.size)
        assertEquals(200.0, calc.deposits[0].amount, 0.001)
    }

    @Test
    fun `buildCardOps injects prepaid deposits into debit card as deduction`() {
        val card = BankAhliEngine.CardInput(
            cardId = "d1",
            accountNo = "11112222",
            accountType = "حساب Debit",
            balance = 500.0,
            cutoff = 0L,
            prepaidDeposits = listOf(
                BankAhliEngine.Deposit(200.0, "2026-01-06 12:00", millis(2026, Calendar.JANUARY, 6))
            ),
            now = millis(2026, Calendar.JANUARY, 15)
        )
        val calc = BankAhliEngine.buildCardOps(card, emptyList())
        assertEquals(1, calc.ops.size)
        assertEquals("ت مدفوع مقدما", calc.ops[0].type)
        assertEquals(-200.0, calc.ops[0].amount, 0.001)
        assertEquals(300.0, calc.total, 0.001)
    }

    @Test
    fun `buildCardOps adds monthly admin fees from cutoff to current month`() {
        val card = BankAhliEngine.CardInput(
            cardId = "d2",
            accountNo = "11112222",
            accountType = "حساب Debit",
            balance = 1000.0,
            cutoff = millis(2026, Calendar.JANUARY, 1, hour = 0),
            adminFeeAmount = 100.0,
            adminFeeMode = 0,
            now = millis(2026, Calendar.MARCH, 15)
        )
        val calc = BankAhliEngine.buildCardOps(card, emptyList())
        val fees = calc.ops.filter { it.type == "مصاريف ادارية" }
        assertEquals(3, fees.size)
        assertTrue(fees.all { it.amount == -100.0 })
        assertEquals(700.0, calc.total, 0.001)
    }

    @Test
    fun `buildCardOps adds percentage transfer fee under matching rule`() {
        val card = BankAhliEngine.CardInput(
            cardId = "d3",
            accountNo = "11112222",
            accountType = "حساب Debit",
            balance = 0.0,
            cutoff = 0L,
            rules = listOf(rule(id = "r1", text = "تم ايداع # في حسابك", kind = "إضافة")),
            transferFees = listOf(
                TransferFee(bankId = "ahli", targetKey = "r1", mode = 2, value = 2.0)
            ),
            now = millis(2026, Calendar.JANUARY, 15)
        )
        val messages = listOf(
            BankAhliEngine.MsgData("bank", "تم إيداع 1000 جنيه في حسابك", millis(2026, Calendar.JANUARY, 10))
        )
        val calc = BankAhliEngine.buildCardOps(card, messages)
        assertEquals(2, calc.ops.size)
        val fee = calc.ops.first { it.type == "مصاريف تحويل" }
        assertEquals(-20.0, fee.amount, 0.001)
        assertEquals(980.0, calc.total, 0.001)
    }

    @Test
    fun `buildCardOps visa total follows latest debt month`() {
        val card = BankAhliEngine.CardInput(
            cardId = "v1",
            accountNo = "99990000",
            accountType = "Visa",
            balance = 0.0,
            cutoff = 0L,
            debtTemplate = "خصم # جنيه",
            now = millis(2026, Calendar.FEBRUARY, 20)
        )
        val messages = listOf(
            BankAhliEngine.MsgData(
                "bank", "تم خصم 2500 جنيه مديونية",
                millis(2026, Calendar.FEBRUARY, 10)
            )
        )
        val calc = BankAhliEngine.buildCardOps(card, messages)
        assertEquals(-2500.0, calc.total, 0.001)
        assertEquals(-2500.0, calc.debtByMonth["2026-02"] ?: 0.0, 0.001)
    }

    // ─── المصاريف ───

    @Test
    fun `feeFor supports fixed and percentage modes`() {
        val fees = listOf(
            TransferFee(bankId = "ahli", targetKey = "fixed", mode = 1, value = 15.0),
            TransferFee(bankId = "ahli", targetKey = "pct", mode = 2, value = 2.5),
            TransferFee(bankId = "ahli", targetKey = "off", mode = 0, value = 10.0)
        )
        assertEquals(15.0, BankAhliEngine.feeFor(fees, "fixed", 1000.0), 0.001)
        assertEquals(25.0, BankAhliEngine.feeFor(fees, "pct", 1000.0), 0.001)
        assertEquals(0.0, BankAhliEngine.feeFor(fees, "off", 1000.0), 0.001)
        assertEquals(0.0, BankAhliEngine.feeFor(fees, "missing", 1000.0), 0.001)
    }

    @Test
    fun `adminDueFor respects mode and history for past months`() {
        // mode 0 = شهري
        assertEquals(100.0, BankAhliEngine.adminDueFor(100.0, 0, "", 2026, 2, 2026 * 12 + 2), 0.001)
        // mode 3 = سنوي (يناير فقط)
        assertEquals(0.0, BankAhliEngine.adminDueFor(100.0, 3, "", 2026, 2, 2026 * 12 + 2), 0.001)
        assertEquals(100.0, BankAhliEngine.adminDueFor(100.0, 3, "", 2026, 1, 2026 * 12 + 2), 0.001)
        // الشهر الماضي بقيمته من السجل
        assertEquals(80.0, BankAhliEngine.adminDueFor(100.0, 0, "2026-1=80", 2026, 1, 2026 * 12 + 2), 0.001)
    }

    // ─── الشهور الناقصة ───

    @Test
    fun `salaryGaps delegates to InstallmentEngine and formats message`() {
        val plan = InstallmentPlan(
            id = "p1",
            cardId = "c1",
            name = "قسط",
            amount = 100.0,
            count = 4,
            firstDate = "2026-01-15 12:00",
            dueDay = 15,
            kind = "ثابت",
            rate = 0.0,
            posted = 0,
            dueMode = "مرتب"
        )
        val msg = BankAhliEngine.salaryGaps(
            plans = listOf(plan),
            salaryPostDates = emptyList(),
            nowYear = 2026,
            nowMonth = Calendar.MARCH
        )
        assertTrue(msg.contains("فبراير 2026"))
        assertTrue(msg.contains("مارس 2026"))

        val none = BankAhliEngine.salaryGaps(
            plans = listOf(plan.copy(dueMode = "ثابت")),
            salaryPostDates = emptyList(),
            nowYear = 2026,
            nowMonth = Calendar.MARCH
        )
        assertEquals("", none)
    }
}
