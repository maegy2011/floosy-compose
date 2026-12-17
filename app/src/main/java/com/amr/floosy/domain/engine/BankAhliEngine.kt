package com.amr.floosy.domain.engine

import com.amr.floosy.data.sms.SmsRuleMatcher
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TreeMap
import java.util.TreeSet
import kotlin.math.abs

/**
 * محرك بنك الأهلي — نسخة Kotlin نقية من BankAhliActivity.java (computeData)
 * و BankCardsStore.java (Rule / Card / Movement) و RulePreview / CentralMatch.
 * بدون أي اعتماديات أندرويد حتى يسهل اختباره على JVM.
 */
object BankAhliEngine {

    const val FMT = "yyyy-MM-dd HH:mm"
    const val BANK_KEY = "ahli"

    const val TYPE_SMS = "sms"
    const val TYPE_MANUAL = "يدوي"
    const val TYPE_TRANSFER_FEE = "مصاريف تحويل"
    const val TYPE_ADMIN_FEE = "مصاريف ادارية"
    const val TYPE_PREPAID_TRANSFER = "ت مدفوع مقدما"
    const val KIND_SUB = "خصم"
    const val CASH_TYPE_PREFIX = "قسط"

    private const val PREPAID_MARK = "مدفوع مقدما"
    private const val VISA_MARK = "Visa"

    private val UNITS = arrayOf("EGP", "جم", "جنيه", "جنيها", "جنيهات", "LE")

    private val AMOUNT_UNIT_REGEX = Regex("[\\d,]+(?:\\.\\d+)?\\s*(?:EGP|جم|جنيه)")
    private val AMOUNT_ANY_REGEX = Regex("[\\d,]+(?:\\.\\d+)?")
    private val AVAIL_REGEX = Regex("(?:المتاح|متاح|الرصيد|رصيد)\\s*[:]?\\s*([\\d,]+(?:\\.\\d+)?)")
    private val PUNCT_EDGE = Regex("^[\\p{Punct}،؛؟]+|[\\p{Punct}،؛؟]+$")
    private val MONTH_KEY_REGEX = Regex("\\d{4}-\\d{2}")

    // ─── أنواع البيانات ───

    /** رسالة خام كما يقرأها SmsReader — نوع مستقل حتى لا يعتمد المحرك على أندرويد. */
    data class MsgData(
        val addr: String,
        val body: String,
        val stamp: Long
    )

    /** عملية مُستخرجة من نص رسالة (المبلغ موجب دائمًا، والإشارة من كلمات الرسالة). */
    data class ParsedOp(
        val amount: Double,
        val account: String = "",
        val isAdd: Boolean = false,
        val isSub: Boolean = false
    ) {
        val conflict: Boolean get() = isAdd && isSub
        val signedAmount: Double
            get() = when {
                isSub && !isAdd -> -amount
                isAdd && !isSub -> amount
                else -> 0.0
            }
    }

    /** صف عملية كما في Op القديم (رسالة / يدوي / قسط / مصاريف). */
    data class OpRow(
        val amount: Double,
        val account: String = "",
        val type: String = TYPE_SMS,
        val dateTime: String = "",
        val stamp: Long = 0L,
        val error: Boolean = false,
        val body: String = "",
        val ruleId: String = "",
        val sender: String = ""
    )

    /** حركة يدوية / قسط مرحّل كما يقرأها المخزن (BankCardsStore.Movement). */
    data class MovRow(
        val amount: Double,
        val account: String = "",
        val type: String = TYPE_MANUAL,
        val dateTime: String = "",
        val stamp: Long = 0L
    )

    /** إيداع مدفوع مقدما محسوب (يُحقن في كارت الديبت كخصم). */
    data class Deposit(
        val amount: Double,
        val dateTime: String,
        val stamp: Long
    )

    /** أحدث رسالة مديونية للفيزا (وكشوفها الشهرية). */
    data class DebtInfo(
        val amount: Double,
        val stamp: Long,
        val byMonth: Map<String, Double> = emptyMap(),
        val monthStamp: Map<String, Long> = emptyMap()
    )

    /** نتيجة مطابقة رسايل الكارت: العمليات + المتاح + المديونية. */
    data class SmsBuild(
        val ops: List<OpRow> = emptyList(),
        val availValue: Double? = null,
        val availStamp: Long = 0L,
        val debtAmount: Double = 0.0,
        val debtStamp: Long = 0L,
        val debtByMonth: Map<String, Double> = emptyMap(),
        val debtMonthStamp: Map<String, Long> = emptyMap()
    )

    /** مدخلات حساب كارت واحد (بديل Card + المخازن في القديم). */
    data class CardInput(
        val cardId: String,
        val accountNo: String = "",
        val accountType: String = "حساب Debit",
        val balance: Double = 0.0,
        val periodStart: Long = 0L,
        val periodBalance: Double = 0.0,
        val rules: List<SmsRule> = emptyList(),
        val debtTemplate: String = "",
        val cutoff: Long = 0L,
        val openingHas: Boolean = false,
        val openingValue: Double = 0.0,
        val openingSavedAt: Long = 0L,
        val movements: List<MovRow> = emptyList(),
        val posted: List<OpRow> = emptyList(),
        val adminFeeAmount: Double = 0.0,
        val adminFeeMode: Int = 0,
        val adminFeeHistory: String = "",
        val transferFees: List<TransferFee> = emptyList(),
        val prepaidDeposits: List<Deposit> = emptyList(),
        val opModes: Map<String, Int> = emptyMap(),
        val gaps: String = "",
        val now: Long = System.currentTimeMillis()
    )

    /** نتيجة حساب الكارت (بديل CardData القديمة). */
    data class CardCalc(
        val ops: List<OpRow> = emptyList(),
        val total: Double = 0.0,
        val balancesByMonth: Map<String, Double> = emptyMap(),
        val debtByMonth: Map<String, Double> = emptyMap(),
        val deposits: List<Deposit> = emptyList(),
        val gaps: String = "",
        val availValue: Double? = null,
        val availStamp: Long = 0L
    )

    // ─── الأدوات ───

    fun fmt(t: Long, f: String = FMT): String =
        SimpleDateFormat(f, Locale.US).format(Date(t))

    fun formatMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)

    /** توحيد الأرقام العربية/الفارسية وفواصل الكسور (نفس normDigits القديم). */
    fun normalizeDigits(s: String?): String {
        if (s == null) return ""
        val b = StringBuilder(s.length)
        for (ch in s) {
            when {
                ch in '\u0660'..'\u0669' -> b.append('0' + (ch - '\u0660'))
                ch in '\u06F0'..'\u06F9' -> b.append('0' + (ch - '\u06F0'))
                ch == '٫' -> b.append('.')
                ch == '٬' || ch == ',' -> b.append(',')
                else -> b.append(ch)
            }
        }
        return b.toString()
    }

    /** مفاتيح المطابقة: الكلمات الثابتة بعد استبعاد الأرقام ووحدات العملة (ruleKeys القديم). */
    fun ruleKeys(text: String?): List<String> {
        val out = ArrayList<String>()
        if (text == null) return out
        val b = normalizeDigits(text)
        for (raw in b.split(Regex("\\s+"))) {
            val w = raw.replace(PUNCT_EDGE, "")
            if (w.isEmpty() || w.any { it.isDigit() }) continue
            if (UNITS.any { it == w }) continue
            if (!out.contains(w)) out.add(w)
        }
        return out
    }

    fun isPrepaid(accountType: String?): Boolean =
        accountType != null && accountType.contains(PREPAID_MARK)

    fun isVisa(accountType: String?): Boolean =
        accountType != null && accountType.contains(VISA_MARK)

    /** Debit = مش مدفوع مقدمًا ومش فيزا (نظير isDebit في BankAhliActivity). */
    fun isDebit(accountType: String?): Boolean =
        !isPrepaid(accountType) && !isVisa(accountType)

    // ─── تنبيهات الأرصدة المفلترة على البنك (نظير BalanceAlertsView.scoped) ───

    data class ScopedAlert(val alert: BalanceAlert, val balance: Double)

    fun scopeAlertMatch(bank: String?, scopeKey: String, label: String?): Boolean {
        val b = bank?.trim().orEmpty()
        if (b.isEmpty()) return false
        if (b == scopeKey || (!label.isNullOrBlank() && b == label.trim())) return true
        if (scopeKey == "central") {
            return b == "المركزي" || b == "central" || b == "المركزى"
        }
        return false
    }

    /**
     * تنبيهات النطاق المحققة فقط مع الرصيد المعروض لكل تنبيه:
     * بلا حساب → إجمالي البنك المعروض؛ بحساب → رصيد الكارت المطابق لآخر أرقام الحساب.
     */
    fun scopedAlerts(
        alerts: List<BalanceAlert>,
        scopeKey: String,
        label: String?,
        cards: List<BankCard>,
        cardBalances: Map<String, Double>,
        bankBalance: Double
    ): List<ScopedAlert> {
        val out = ArrayList<ScopedAlert>()
        for (a in alerts) {
            if (!scopeAlertMatch(a.bank, scopeKey, label)) continue
            val acc = a.account.filter { it in '0'..'9' }
            val bal: Double
            if (acc.isEmpty()) {
                bal = bankBalance
            } else {
                val card = cards.firstOrNull { c ->
                    val sameBank = c.bankId == scopeKey
                    if (!sameBank) return@firstOrNull false
                    val no = c.accountNo.trim()
                    no.isNotEmpty() && (no.endsWith(acc) || acc.endsWith(no))
                } ?: continue
                bal = cardBalances[card.id] ?: card.balance
            }
            if (CentralEngine.alertHit(a, bal)) out.add(ScopedAlert(a, bal))
        }
        return out
    }

    /** أنواع الحركات النقدية اللي تدخل الرصيد كالحركات اليدوية (isCashType القديم). */
    fun isCashType(type: String?): Boolean {
        if (type == null) return false
        return type == TYPE_MANUAL ||
            type == TYPE_TRANSFER_FEE ||
            type == TYPE_ADMIN_FEE ||
            type.startsWith(CASH_TYPE_PREFIX)
    }

    fun monthKey(dateTime: String?): String {
        val s = dateTime?.trim().orEmpty()
        if (s.length < 7) return ""
        val head = s.substring(0, 7)
        return if (MONTH_KEY_REGEX.matches(head)) head else ""
    }

    fun monthKeyOf(stamp: Long): String {
        if (stamp <= 0L) return ""
        return fmt(stamp).take(7)
    }

    fun opModeKey(dateTime: String?, amount: Double, type: String?): String =
        (dateTime ?: "") + "|" +
            String.format(Locale.US, "%.2f", amount) + "|" +
            (type ?: "")

    // ─── قراءة الرسالة ───

    /** قيمة «المتاح» من الرسالة — null لو غير موجودة (parseAvail القديم لكن بدون NaN). */
    fun parseAvail(body: String?): Double? {
        if (body == null) return null
        return try {
            val b = normalizeDigits(body)
            val m = AVAIL_REGEX.find(b) ?: return null
            m.groupValues[1].replace(",", "").toDoubleOrNull()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * استخراج المبلغ ورقم الحساب من رسالة تحويل/خصم/إيداع (parseTransfer القديم).
     * الإشارة تُستنتج من الكلمات: «خصم» = خصم، وكلمات الإضافة/التحويل/الإيداع/السداد = إضافة.
     * ترجع null لو الرسالة مش عملية تحويل.
     */
    fun parseTransfer(body: String?): ParsedOp? {
        if (body == null) return null
        val b = normalizeDigits(body)
        val isTransfer = b.contains("اضاف") || b.contains("إضاف") ||
            b.contains("تحويل") || b.contains("ايداع") || b.contains("إيداع") ||
            b.contains("خصم") || b.contains("سداد")
        if (!isTransfer) return null
        val amount: Double = try {
            val m = AMOUNT_UNIT_REGEX.find(b)
            if (m != null) {
                m.value.replace(Regex("[^\\d.]"), "").toDoubleOrNull() ?: return null
            } else {
                val m2 = AMOUNT_ANY_REGEX.find(b) ?: return null
                m2.value.replace(",", "").toDoubleOrNull() ?: return null
            }
        } catch (_: Exception) {
            return null
        }
        var account = ""
        var ai = b.indexOf("لحساب")
        if (ai < 0) ai = b.indexOf("حساب")
        if (ai < 0) ai = b.indexOf("لبطاقة")
        if (ai < 0) ai = b.indexOf("بطاقة")
        if (ai >= 0) {
            val ma = Regex("\\d+").find(b.substring(ai))
            if (ma != null) account = ma.value
        }
        val sub = b.contains("خصم")
        val add = !sub && (
            b.contains("اضاف") || b.contains("إضاف") ||
                b.contains("تحويل") || b.contains("ايداع") ||
                b.contains("إيداع") || b.contains("سداد")
            )
        return ParsedOp(abs(amount), account, isAdd = add, isSub = sub)
    }

    // ─── مطابقة القواعد ───

    /**
     * مطابقة نص قاعدة لرسالة: القالب بـ # يطابق أجزاءه بالترتيب (CentralMatch)،
     * والقالب القديم بلا # يطابق بشرط وجود كل كلماته الثابتة (ruleKeys).
     * وللمدفوع مقدمًا: أي رقم (4 خانات فأكثر) في القاعدة لازم يظهر في الرسالة.
     */
    private fun matchesRuleText(
        ruleText: String?,
        body: String?,
        nb: String,
        prepaid: Boolean
    ): Boolean {
        if (ruleText == null || body == null) return false
        val hit = if (ruleText.contains("#")) {
            SmsRuleMatcher.matches(ruleText, body)
        } else {
            val keys = ruleKeys(ruleText)
            keys.isNotEmpty() && keys.all { nb.contains(it) }
        }
        if (!hit) return false
        if (prepaid) {
            val ruleNums = Regex("\\d+").findAll(normalizeDigits(ruleText))
                .map { it.value }
                .filter { it.length >= 4 }
                .toList()
            if (ruleNums.isNotEmpty() && ruleNums.none { nb.contains(it) }) return false
        }
        return true
    }

    /** أول قاعدة مطابقة للرسالة — null لو مفيش (matchRule القديم). */
    fun matchRule(rules: List<SmsRule>, body: String?, prepaid: Boolean = false): SmsRule? {
        if (body == null) return null
        val nb = normalizeDigits(body)
        for (rule in rules) {
            if (matchesRuleText(rule.text, body, nb, prepaid)) return rule
        }
        return null
    }

    // ─── المديونية (الفيزا) ───

    /** مفاتيح قالب المديونية: قالب # يرجع أجزاءه، والقديم يرجع كلماته الثابتة. */
    fun debtTemplateKeys(template: String?): List<String> {
        if (template == null || template.trim().isEmpty()) return emptyList()
        return if (template.contains("#")) SmsRuleMatcher.ruleKeys(template)
        else ruleKeys(template)
    }

    /** أحدث رسالة مديونية من قائمة رسايل (وكشوفها الشهرية) — null لو مفيش. */
    fun latestDebt(messages: List<MsgData>, template: String?, cutoff: Long = 0L): DebtInfo? {
        val tpl = template?.trim().orEmpty()
        if (tpl.isEmpty()) return null
        val hash = tpl.contains("#")
        val keys = if (hash) SmsRuleMatcher.ruleKeys(tpl) else ruleKeys(tpl)
        if (!hash && keys.size < 2) return null
        var stamp = 0L
        var amount = 0.0
        val byMonth = TreeMap<String, Double>()
        val monthStamp = TreeMap<String, Long>()
        for (m in messages) {
            val body = m.body
            if (body.isEmpty() || m.stamp < cutoff) continue
            val hit = if (hash) {
                SmsRuleMatcher.matches(tpl, body)
            } else {
                val nb = normalizeDigits(body)
                keys.isNotEmpty() && keys.all { nb.contains(it) }
            }
            if (!hit) continue
            val op = parseTransfer(body) ?: continue
            val neg = -abs(op.amount)
            if (m.stamp > stamp) {
                stamp = m.stamp
                amount = neg
            }
            val mk = monthKeyOf(m.stamp)
            if (mk.isNotEmpty()) {
                val ps = monthStamp[mk]
                if (ps == null || m.stamp > ps) {
                    monthStamp[mk] = m.stamp
                    byMonth[mk] = neg
                }
            }
        }
        if (stamp <= 0L) return null
        return DebtInfo(amount, stamp, byMonth, monthStamp)
    }

    // ─── بناء عمليات الرسايل ───

    /**
     * يقرأ رسايل الفترة من القطع (cutoff) ويطابقها بقواعد الكارت (buildOps).
     * الرسالة اللي مش عملية تحويل تُتجاهل، والمطابقة بالحساب للمدفوع مقدمًا
     * تأخذ الأولوية على القواعد، والتعارض (إضافة وخصم) يُعلَّم error ولا يدخل الرصيد.
     */
    fun buildOps(
        messages: List<MsgData>,
        rules: List<SmsRule>,
        cutoff: Long,
        accountNo: String = "",
        accountType: String = "",
        debtTemplate: String = "",
        debtMessages: List<MsgData> = emptyList()
    ): SmsBuild {
        val prepaid = isPrepaid(accountType)
        val visa = isVisa(accountType)
        val tpl = debtTemplate.trim()
        val debtHash = tpl.contains("#")
        val debtOn = visa && tpl.isNotEmpty() && (debtHash || ruleKeys(tpl).size >= 2)

        val ops = ArrayList<OpRow>()
        var availStamp = 0L
        var availVal: Double? = null
        var debtStamp = 0L
        var debtAmount = 0.0
        val debtMonthAmt = TreeMap<String, Double>()
        val debtMonthStamp = TreeMap<String, Long>()

        fun recordDebt(op: ParsedOp, stamp: Long, body: String) {
            val nb = normalizeDigits(body)
            val hit = if (debtHash) SmsRuleMatcher.matches(tpl, body) else {
                val keys = ruleKeys(tpl)
                keys.isNotEmpty() && keys.all { nb.contains(it) }
            }
            if (!hit) return
            val debtNeg = -abs(op.amount)
            if (stamp > debtStamp) {
                debtStamp = stamp
                debtAmount = debtNeg
            }
            val dmk = monthKeyOf(stamp)
            if (dmk.isNotEmpty()) {
                val ps = debtMonthStamp[dmk]
                if (ps == null || stamp > ps) {
                    debtMonthStamp[dmk] = stamp
                    debtMonthAmt[dmk] = debtNeg
                }
            }
        }

        val accNorm = normalizeDigits(accountNo.trim())
        for (sm in messages) {
            val body = sm.body
            if (body.isEmpty()) continue
            val stamp = sm.stamp
            if (stamp < cutoff) continue
            val parsed = parseTransfer(body) ?: continue

            if (debtOn) recordDebt(parsed, stamp, body)

            var hitAdd = false
            var hitSub = false
            val nb = normalizeDigits(body)

            // المدفوع مقدمًا: فلترة برقم الحساب وكلمة «مدفوع مقدما»
            var accMode = false
            if (prepaid && accNorm.isNotEmpty()) {
                val accHit = nb.contains(accNorm)
                val keyHit = nb.contains("مدفوع") && nb.contains("مقدما")
                if (accHit && keyHit) {
                    accMode = true
                    if (nb.contains("خصم")) hitSub = true else hitAdd = true
                }
            }

            var hitRule = ""
            if (!accMode) {
                for (rl in rules) {
                    if (!matchesRuleText(rl.text, body, nb, prepaid)) continue
                    if (rl.kind == KIND_SUB) hitSub = true else hitAdd = true
                    if (hitRule.isEmpty()) hitRule = rl.id
                }
            }

            // قيمة «المتاح» تُقرأ للمدفوع مقدمًا والديبت فقط؛ الفيزا تعتمد على المديونية
            if ((hitAdd || hitSub) && (prepaid || !visa)) {
                val av = parseAvail(body)
                if (av != null && stamp > availStamp) {
                    availStamp = stamp
                    availVal = av
                }
            }

            val dt = fmt(stamp)
            if (hitAdd && hitSub) {
                ops.add(
                    OpRow(abs(parsed.amount), parsed.account, TYPE_SMS, dt, stamp, true, body, hitRule, sm.addr)
                )
            } else if (hitAdd) {
                ops.add(
                    OpRow(abs(parsed.amount), parsed.account, TYPE_SMS, dt, stamp, false, body, hitRule, sm.addr)
                )
            } else if (hitSub) {
                ops.add(
                    OpRow(-abs(parsed.amount), parsed.account, TYPE_SMS, dt, stamp, false, body, hitRule, sm.addr)
                )
            }
        }

        // رسايل المديونية تُقرأ من مدى أوسع حتى الرسالة القديمة تحدّث كشف شهرها
        if (debtOn) {
            for (dm in debtMessages) {
                val body = dm.body
                if (body.isEmpty()) continue
                val parsed = parseTransfer(body) ?: continue
                recordDebt(parsed, dm.stamp, body)
            }
        }

        return SmsBuild(
            ops = ops,
            availValue = availVal,
            availStamp = availStamp,
            debtAmount = debtAmount,
            debtStamp = debtStamp,
            debtByMonth = debtMonthAmt,
            debtMonthStamp = debtMonthStamp
        )
    }

    // ─── المصاريف ───

    /** مصاريف التحويل لقاعدة: ثابت (mode 1) أو نسبة مئوية (mode 2) — نفس TransferFeeStore. */
    fun feeFor(fees: List<TransferFee>, ruleId: String, absAmount: Double): Double {
        val f = fees.firstOrNull { it.targetKey == ruleId } ?: return 0.0
        return when (f.mode) {
            1 -> if (f.value > 0.0) f.value else 0.0
            2 -> if (f.value > 0.0 && absAmount > 0.0) {
                Math.round(absAmount * f.value / 100.0 * 100.0) / 100.0
            } else {
                0.0
            }
            else -> 0.0
        }
    }

    /** هل المصاريف الإدارية مستحقة في الشهر ده؟ (AdminFeeStore.isDue) */
    fun isAdminFeeDue(mode: Int, month1to12: Int): Boolean = when (mode) {
        0 -> true
        1 -> month1to12 == 1 || month1to12 == 4 || month1to12 == 7 || month1to12 == 10
        2 -> month1to12 == 1 || month1to12 == 7
        else -> month1to12 == 1
    }

    /** تحويل سجل المصاريف "2026-1=100;2026-2=100" إلى خريطة. */
    fun parseFeeHistory(history: String?): Map<String, Double> {
        val out = HashMap<String, Double>()
        val s = history.orEmpty()
        if (s.isEmpty()) return out
        for (e in s.split(";")) {
            val kv = e.split("=")
            if (kv.size == 2) {
                val v = kv[1].trim().toDoubleOrNull()
                if (v != null) out[kv[0].trim()] = v
            }
        }
        return out
    }

    /**
     * المبلغ المستحق لشهر معيّن — الشهور الماضية تاخد قيمتها من السجل إن وُجدت
     * وإلا القيمة الحالية (AdminFeeStore.dueFor).
     */
    fun adminDueFor(
        amount: Double,
        mode: Int,
        history: String?,
        year: Int,
        month1to12: Int,
        curYm: Int
    ): Double {
        if (amount <= 0.0) return 0.0
        if (!isAdminFeeDue(mode, month1to12)) return 0.0
        val key = "$year-$month1to12"
        val wantYm = year * 12 + (month1to12 - 1)
        if (wantYm < curYm) {
            val h = parseFeeHistory(history)
            return h[key] ?: amount
        }
        return amount
    }

    // ─── الإجمالي ───

    /**
     * حساب رصيد الكارت من العمليات (computeTotal القديم لغير المدفوع مقدمًا).
     * لو أحدث قيمة «متاح» بعد الافتتاحي والكارت مش فيزا، المتاح هو الأساس
     * وتُضاف عليه الحركات النقدية. غير كده الأساس هو الافتتاحي أو رصيد الفترة/الرصيد.
     */
    fun computeTotal(
        prepaid: Boolean,
        visa: Boolean,
        ops: List<OpRow>,
        base: Double,
        hasPeriod: Boolean,
        openSetD: Boolean,
        postedSum: Double,
        availValue: Double?,
        availStamp: Long,
        openTs: Long,
        opMode: (OpRow) -> Int = { 0 }
    ): Double {
        if (prepaid) return base
        if (availValue != null && availStamp > openTs && !visa) {
            var total = availValue
            for (op in ops) if (isCashType(op.type)) total += op.amount
            for (op in ops) {
                if (op.type == TYPE_PREPAID_TRANSFER && !op.error && opMode(op) == 0) {
                    total += op.amount
                }
            }
            return total
        }
        var total = base
        if (!hasPeriod && !openSetD) total += postedSum
        for (op in ops) {
            when {
                op.type == TYPE_SMS && !op.error -> total += op.amount
                op.type == TYPE_TRANSFER_FEE || op.type == TYPE_ADMIN_FEE -> total += op.amount
                (hasPeriod || openSetD) && isCashType(op.type) -> total += op.amount
                op.type == TYPE_PREPAID_TRANSFER && !op.error && opMode(op) == 0 -> total += op.amount
            }
        }
        return total
    }

    // ─── حساب الكارت كامل (computeData القديم) ───

    /**
     * يحسب كارت واحد كامل: الحركات اليدوية + الأقساط المرحّلة + عمليات الرسايل
     * + إيداعات المدفوع مقدمًا المحقونة + المصاريف الإدارية + مصاريف التحويل،
     * ثم يرتبها بالتاريخ وينتج الإجمالي والأرصدة الشهرية.
     */
    fun buildCardOps(
        card: CardInput,
        messages: List<MsgData>,
        debtMessages: List<MsgData> = messages
    ): CardCalc {
        val prepaid = isPrepaid(card.accountType)
        val visa = isVisa(card.accountType)
        val cutoff = card.cutoff
        val sms = buildOps(
            messages = messages,
            rules = card.rules,
            cutoff = cutoff,
            accountNo = card.accountNo,
            accountType = card.accountType,
            debtTemplate = card.debtTemplate,
            debtMessages = debtMessages
        )

        val ops = ArrayList<OpRow>()
        for (m in card.movements) {
            if (m.stamp < cutoff) continue
            ops.add(
                OpRow(
                    amount = m.amount,
                    account = m.account,
                    type = m.type.ifEmpty { TYPE_MANUAL },
                    dateTime = m.dateTime,
                    stamp = m.stamp
                )
            )
        }
        var postedSum = 0.0
        for (p in card.posted) {
            if (p.stamp < cutoff) continue
            ops.add(p)
            postedSum += p.amount
        }
        ops.addAll(sms.ops)

        val hasOpen = card.openingHas
        val openVal = if (hasOpen) card.openingValue else Double.NaN
        val openTs = if (hasOpen) card.openingSavedAt else 0L
        val depBase = if (hasOpen) card.openingValue else card.periodBalance

        val mCur = TreeMap<String, Double>()
        val deposits = ArrayList<Deposit>()

        // ─── المدفوع مقدمًا: حساب الإيداعات المحسوبة والسلسلة الشهرية ───
        if (prepaid) {
            val allAsc = ops.sortedBy { it.stamp }
            var lastAvail = depBase
            var gapNet = 0.0
            for (o in allAsc) {
                if (o.error) continue
                gapNet += -o.amount
                if (o.type != TYPE_SMS || o.body.isEmpty()) continue
                val av = parseAvail(o.body) ?: continue
                val dv = av - lastAvail + gapNet
                gapNet = 0.0
                lastAvail = av
                if (Math.abs(dv) < 0.005) continue
                if (dv > 0.0) deposits.add(Deposit(dv, o.dateTime, o.stamp))
            }
            val byM = TreeMap<String, MutableList<OpRow>>()
            for (o in ops) {
                if (o.error) continue
                val mk = monthKey(o.dateTime)
                if (mk.isEmpty()) continue
                byM.getOrPut(mk) { ArrayList() }.add(o)
            }
            var carry = Double.NaN
            for ((mk, list) in byM) {
                val sorted = list.sortedBy { it.stamp }
                var cur = carry
                var touched = false
                for (o in sorted) {
                    if (o.type == TYPE_SMS) {
                        if (o.amount > 0.0) {
                            if (cur.isNaN()) cur = depBase
                            cur += o.amount
                            touched = true
                        } else {
                            val av = if (o.body.isEmpty()) null else parseAvail(o.body)
                            if (av != null) {
                                cur = av
                                touched = true
                            }
                        }
                    } else if (o.type == TYPE_MANUAL && o.amount > 0.0) {
                        if (cur.isNaN()) cur = depBase
                        cur += o.amount
                        touched = true
                    }
                }
                if (!touched) cur = carry
                mCur[mk] = cur
                if (!cur.isNaN()) carry = cur
            }
        }

        // كل إيداع محسوب للمدفوع مقدمًا يقابله خصم في الديبت بنفس التاريخ والطابع
        if (!prepaid && !visa) {
            for (d in card.prepaidDeposits) {
                val absD = Math.abs(d.amount)
                ops.add(
                    OpRow(
                        amount = -absD,
                        account = card.accountNo,
                        type = TYPE_PREPAID_TRANSFER,
                        dateTime = d.dateTime,
                        stamp = d.stamp,
                        error = false,
                        body = "تحويل تلقائي للمدفوع مقدما: -" + formatMoney(absD),
                        sender = "\uD83D\uDD01"
                    )
                )
            }
        }

        // رسايل المديونية صارت رصيدًا لا حركة — تُحذف من العمليات لو أحدث من الافتتاحي
        if (visa && sms.debtStamp > 0L && sms.debtStamp > openTs) {
            val debtStamps = sms.debtMonthStamp.values.toSet()
            val it = ops.iterator()
            while (it.hasNext()) {
                if (debtStamps.contains(it.next().stamp)) it.remove()
            }
        }

        val startCut = if (cutoff > 0L) cutoff else card.now - 180L * 24L * 3600L * 1000L

        // ─── المصاريف الإدارية: أول كل شهر من بداية الفوترة حتى الشهر الحالي ───
        if (card.adminFeeAmount > 0.0) {
            try {
                val c1 = Calendar.getInstance()
                c1.timeInMillis = startCut
                val y1 = c1.get(Calendar.YEAR)
                val m1 = c1.get(Calendar.MONTH)
                val c2 = Calendar.getInstance()
                c2.timeInMillis = card.now
                val y2 = c2.get(Calendar.YEAR)
                val m2 = c2.get(Calendar.MONTH)
                val curYm = y2 * 12 + m2
                for (ym in (y1 * 12 + m1)..(y2 * 12 + m2)) {
                    val yy = ym / 12
                    val mm = ym % 12 + 1
                    val fee = adminDueFor(
                        card.adminFeeAmount, card.adminFeeMode, card.adminFeeHistory,
                        yy, mm, curYm
                    )
                    if (fee <= 0.0) continue
                    val fc = Calendar.getInstance()
                    fc.clear()
                    fc.set(yy, mm - 1, 1, 0, 0, 0)
                    val fst = fc.timeInMillis
                    if (fst < cutoff) continue
                    val fdt = String.format(Locale.US, "%04d-%02d-01 00:00", yy, mm)
                    ops.add(OpRow(-Math.abs(fee), card.accountNo, TYPE_ADMIN_FEE, fdt, fst))
                }
            } catch (_: Exception) {
                // فشل حساب شهر لا يوقف بقية الحساب
            }
        }

        // ─── رسوم التحويل: سطر خصم فوق العملية بنفس طابعها ───
        val withFee = ArrayList<OpRow>()
        for (o in ops) {
            if (o.type == TYPE_SMS && !o.error && o.ruleId.isNotEmpty()) {
                val f = feeFor(card.transferFees, o.ruleId, Math.abs(o.amount))
                if (f > 0.0) {
                    withFee.add(
                        OpRow(-Math.abs(f), o.account, TYPE_TRANSFER_FEE, o.dateTime, o.stamp)
                    )
                }
            }
            withFee.add(o)
        }

        // الترتيب بالتاريخ المكتوب (الأحدث أولًا) — كما في القديم
        val sortedOps = withFee.sortedWith(
            compareByDescending<OpRow> { InstallmentEngine.parseDate(it.dateTime) }
                .thenByDescending { it.stamp }
        )

        val hasPeriod = if (!prepaid && !visa) false else card.periodStart > 0L
        val openSetD = !prepaid && !visa && hasOpen
        val opModeFn: (OpRow) -> Int = { op ->
            card.opModes[opModeKey(op.dateTime, op.amount, op.type)] ?: 0
        }

        var total: Double
        if (prepaid) {
            var t = depBase
            for (v in mCur.values) if (!v.isNaN()) t = v
            total = t
        } else {
            val base = if (hasOpen) openVal else if (hasPeriod) card.periodBalance else card.balance
            total = computeTotal(
                prepaid = false,
                visa = visa,
                ops = sortedOps,
                base = base,
                hasPeriod = hasPeriod,
                openSetD = openSetD,
                postedSum = postedSum,
                availValue = sms.availValue,
                availStamp = sms.availStamp,
                openTs = openTs,
                opMode = opModeFn
            )
        }

        // أرصدة الديبت الشهرية للعرض فقط ولا تُغيّر الإجمالي
        if (!prepaid && !visa) {
            val dBase = if (hasOpen) openVal else if (hasPeriod) card.periodBalance else card.balance
            val allM = TreeSet<String>()
            for (o in sortedOps) {
                val mk = monthKey(o.dateTime)
                if (mk.isNotEmpty()) allM.add(mk)
            }
            val mSum = TreeMap<String, Double>()
            for (o in sortedOps) {
                if (o.error) continue
                var a = 0.0
                var use = false
                when {
                    o.type == TYPE_SMS -> {
                        a = o.amount
                        use = true
                    }
                    o.type == TYPE_TRANSFER_FEE || o.type == TYPE_ADMIN_FEE -> {
                        a = o.amount
                        use = true
                    }
                    isCashType(o.type) -> {
                        if (hasPeriod || openSetD) {
                            a = o.amount
                            use = true
                        } else if (o.type.startsWith(CASH_TYPE_PREFIX)) {
                            a = o.amount
                            use = true
                        }
                    }
                    o.type == TYPE_PREPAID_TRANSFER && opModeFn(o) == 0 -> {
                        a = o.amount
                        use = true
                    }
                }
                if (!use) continue
                val mk = monthKey(o.dateTime)
                if (mk.isEmpty()) continue
                mSum[mk] = (mSum[mk] ?: 0.0) + a
            }
            var run = dBase
            for (k in allM) {
                val s = mSum[k]
                if (s != null) run += s
                mCur[k] = run
            }
        }

        // مجاميع الفيزا الشهرية ونفس بنود الإجمالي، ثم الإجمالي من أحدث شهر
        val debtByMonth = TreeMap<String, Double>()
        if (visa) {
            for ((k, v) in sms.debtByMonth) debtByMonth[k] = v
            val vSum = TreeMap<String, Double>()
            for (o in sortedOps) {
                if (o.error) continue
                var a = 0.0
                var use = false
                when {
                    o.type == TYPE_SMS -> {
                        a = o.amount
                        use = true
                    }
                    o.type == TYPE_TRANSFER_FEE || o.type == TYPE_ADMIN_FEE -> {
                        a = o.amount
                        use = true
                    }
                    isCashType(o.type) -> {
                        if (hasPeriod || openSetD) {
                            a = o.amount
                            use = true
                        }
                    }
                    o.type == TYPE_PREPAID_TRANSFER && opModeFn(o) == 0 -> {
                        a = o.amount
                        use = true
                    }
                }
                if (!use) continue
                val mk = monthKey(o.dateTime)
                if (mk.isEmpty()) continue
                vSum[mk] = (vSum[mk] ?: 0.0) + a
            }
            val months = TreeSet<String>()
            months.addAll(vSum.keys)
            months.addAll(debtByMonth.keys)
            val last = months.lastOrNull()
            if (last != null) {
                val ld = debtByMonth[last]
                val ls = vSum[last] ?: 0.0
                total = if (ld == null) ls else ld + ls
            }
        }

        return CardCalc(
            ops = sortedOps,
            total = total,
            balancesByMonth = mCur,
            debtByMonth = debtByMonth,
            deposits = deposits,
            gaps = card.gaps,
            availValue = sms.availValue,
            availStamp = sms.availStamp
        )
    }

    // ─── الشهور الناقصة من جدول المرتب ───

    /** الشهور الناقصة في جدول المرتب لخطط الكارت — رسالة جاهزة للعرض (gapsMsg). */
    fun salaryGaps(
        plans: List<InstallmentPlan>,
        salaryPostDates: List<String>,
        nowYear: Int,
        nowMonth: Int
    ): String {
        val gaps = InstallmentEngine.salaryGaps(plans, salaryPostDates, nowYear, nowMonth)
        return InstallmentEngine.gapsMsg(gaps)
    }
}
