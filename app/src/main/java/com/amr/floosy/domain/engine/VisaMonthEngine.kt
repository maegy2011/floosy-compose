package com.amr.floosy.domain.engine

import com.amr.floosy.data.SmsParser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TreeMap
import kotlin.math.abs

/**
 * كشف حساب الفيزا الشهري — نسخة Kotlin نقية من VisaMonthStore.java القديمة،
 * لكن بدل التخزين في SharedPreferences تُحسب الكشوف حيًّا من رسايل SmsReader.
 * بدون أي اعتماديات أندرويد حتى يسهل اختبارها على JVM.
 *
 * شهر الشهر مفتاحه yyyy-MM (كما في القديم: visa_month_<cardId> + مفتاح الشهر).
 */
object VisaMonthEngine {

    const val FMT = "yyyy-MM-dd HH:mm"
    const val TYPE_DEBIT = "debit"
    const val TYPE_CREDIT = "credit"
    const val TYPE_UNKNOWN = ""
    const val UNKNOWN_SENDER = "غير معروف"

    val MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val DEBIT_WORDS = arrayOf(
        "خصم", "سحب", "شراء", "دفع", "مدين",
        "debit", "purchase", "withdraw", "withdrew", "spent"
    )
    private val CREDIT_WORDS = arrayOf(
        "إيداع", "ايداع", "إضافة", "اضافة", "أضيف", "اضيف",
        "استرداد", "مرتجع", "credit", "deposit", "refund", "cashback"
    )

    /** شهر مرجعي: السنة + الشهر بصفر-الأساس (0 = يناير), نفس CentralEngine. */
    data class MonthRef(val year: Int, val month: Int)

    /** رسالة خام كما يقرأها SmsReader — نوع مستقل حتى لا يعتمد المحرك على أندرويد. */
    data class SmsEntry(
        val addr: String,
        val body: String,
        val dt: Long
    )

    /** صف في كشف الشهر — نفس حقول VisaMonthStore.OpData القديمة. */
    data class VisaMonthRow(
        val amount: Double,
        val type: String = TYPE_UNKNOWN,
        val account: String = "",
        val merchant: String = "",
        val dateTime: String = "",
        val stamp: Long = 0L,
        val sender: String = "",
        val body: String = "",
        val currency: String = ""
    ) {
        val isDebit: Boolean get() = type == TYPE_DEBIT
        val isCredit: Boolean get() = type == TYPE_CREDIT
        val isClassified: Boolean get() = isDebit || isCredit

        /** المبلغ بإشارة: الخصم سالب والإضافة موجب (كما في جدول الفيزا القديم). */
        val signedAmount: Double
            get() = when {
                isCredit -> abs(amount)
                isDebit -> -abs(amount)
                else -> 0.0
            }
    }

    /** ملخص الشهر: الخصم والإضافة والصافي (الصافي = إضافة - خصم). */
    data class MonthSummary(
        val key: String = "",
        val rows: List<VisaMonthRow> = emptyList(),
        val debit: Double = 0.0,
        val credit: Double = 0.0,
        val unknownCount: Int = 0
    ) {
        val net: Double get() = credit - debit
        val count: Int get() = rows.size
        val isEmpty: Boolean get() = rows.isEmpty()
    }

    /** صف جدول تصنيف الرسايل حسب المرسل (شاشة إعدادات الرسايل). */
    data class SenderCount(
        val sender: String,
        val count: Int
    )

    // ─── أدوات التاريخ والشهور ───

    fun fmt(t: Long, f: String = FMT): String =
        SimpleDateFormat(f, Locale.US).format(Date(t))

    fun formatTime(t: Long): String = fmt(t, FMT)

    fun formatMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)

    /** الشهر الحالي (سنة + شهر بصفر-الأساس). */
    fun currentMonth(now: Long = System.currentTimeMillis()): MonthRef {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        return MonthRef(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
    }

    fun monthOf(t: Long): MonthRef {
        val c = Calendar.getInstance()
        c.timeInMillis = t
        return MonthRef(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
    }

    /** إزاحة الشهر بعدد صحيح موجب أو سالب مع ضبط السنة عند تجاوز الحدود. */
    fun shiftMonth(ref: MonthRef, delta: Int): MonthRef {
        val total = ref.year * 12 + ref.month + delta
        return MonthRef(Math.floorDiv(total, 12), Math.floorMod(total, 12))
    }

    fun monthLabel(ref: MonthRef): String {
        val name = if (ref.month in MONTHS.indices) MONTHS[ref.month] else ""
        return "$name ${ref.year}"
    }

    /** مفتاح الشهر بصيغة yyyy-MM. */
    fun monthKey(ref: MonthRef): String =
        String.format(Locale.US, "%04d-%02d", ref.year, ref.month + 1)

    /** مفتاح الشهر من طابع زمني؛ فاضي لو الطابع غير صالح. */
    fun monthKeyOf(t: Long): String {
        if (t <= 0L) return ""
        return monthKey(monthOf(t))
    }

    fun parseMonthKey(key: String?): MonthRef? {
        if (key == null) return null
        val p = key.trim().split("-")
        if (p.size != 2) return null
        return try {
            val y = p[0].toInt()
            val m = p[1].toInt()
            if (y <= 0 || m < 1 || m > 12) null else MonthRef(y, m - 1)
        } catch (_: Exception) {
            null
        }
    }

    /** إزاحة مفتاح شهر نصي (yyyy-MM)؛ يرجع فاضي لو المفتاح غير صالح. */
    fun shiftMonthKey(key: String?, delta: Int): String {
        val ref = parseMonthKey(key) ?: return ""
        return monthKey(shiftMonth(ref, delta))
    }

    /** اسم الشهر بالعربي من مفتاح yyyy-MM مثل "ديسمبر 2026". */
    fun monthLabelKey(key: String?): String {
        val ref = parseMonthKey(key) ?: return ""
        return monthLabel(ref)
    }

    /** أول لحظة في الشهر (منتصف الليل). */
    fun monthStart(ref: MonthRef): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(ref.year, ref.month, 1, 0, 0, 0)
        return c.timeInMillis
    }

    /** هل الطابع الزمني داخل الشهر المطلوب؟ */
    fun inMonth(t: Long, ref: MonthRef): Boolean {
        if (t <= 0L) return false
        val c = Calendar.getInstance()
        c.timeInMillis = t
        return c.get(Calendar.YEAR) == ref.year && c.get(Calendar.MONTH) == ref.month
    }

    // ─── النصوص والأرقام ───

    /** توحيد الأرقام العربية والفارسية إلى أرقام لاتينية. */
    fun normalizeDigits(text: String?): String {
        if (text == null) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
                in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // ─── فلترة الحساب ───

    /**
     * مفاتيح مطابقة حساب البطاقة: الرقم كاملًا وآخر 4 أرقام (بعد التوحيد).
     * قائمة فاضية لو مفيش رقم حساب صالح (أقل من 4 أرقام).
     */
    fun accountKeys(accountNo: String?): List<String> {
        val norm = normalizeDigits(accountNo).trim()
        if (norm.isEmpty()) return emptyList()
        val digits = norm.filter { it.isDigit() }
        if (digits.length < 4) return emptyList()
        val keys = ArrayList<String>(2)
        keys.add(digits)
        val last4 = digits.takeLast(4)
        if (last4 != digits) keys.add(last4)
        return keys
    }

    /**
     * هل الرسالة تخص حساب البطاقة؟ يطابق الرقم كاملًا أو آخر 4 أرقام.
     * لو البطاقة بلا رقم حساب (أقل من 4 أرقام) نعتبر الرسالة مطابقة حتى لا
     * يختفي الكشف كله — نفس سلوك القواعد القديمة اللي كانت بتطابق أي رسالة.
     */
    fun matchesAccount(body: String?, accountNo: String?): Boolean {
        val keys = accountKeys(accountNo)
        if (keys.isEmpty()) return true
        val text = normalizeDigits(body)
        for (k in keys) if (text.contains(k)) return true
        return false
    }

    // ─── تصنيف العملية (خصم / إضافة) ───

    /**
     * تصنيف نص الرسالة: نوع SmsParser له الأولوية، وإلا كلمات الخصم/الإضافة.
     * يرجع TYPE_UNKNOWN لو مش واضح.
     */
    fun classify(body: String?, parsedType: String? = null): String {
        val t = parsedType?.trim()?.lowercase(Locale.US).orEmpty()
        if (t.isNotEmpty()) {
            if (t == TYPE_DEBIT || t.contains("debit") || t.contains("withdraw") ||
                t.contains("خصم") || t.contains("سحب")
            ) return TYPE_DEBIT
            if (t == TYPE_CREDIT || t.contains("credit") || t.contains("deposit") ||
                t.contains("إضاف") || t.contains("اضاف")
            ) return TYPE_CREDIT
        }
        val text = normalizeDigits(body).lowercase(Locale.US)
        if (text.isEmpty()) return TYPE_UNKNOWN
        for (w in DEBIT_WORDS) if (text.contains(w)) return TYPE_DEBIT
        for (w in CREDIT_WORDS) if (text.contains(w)) return TYPE_CREDIT
        return TYPE_UNKNOWN
    }

    /** اسم التصنيف بالعربي للعرض. */
    fun typeLabel(type: String?): String = when (type) {
        TYPE_DEBIT -> "خصم"
        TYPE_CREDIT -> "إضافة"
        else -> "غير محدد"
    }

    // ─── تحويل الرسايل لصفوف ───

    /** يحوّل رسالة واحدة لصف عملية، أو null لو مش عملية (بلا مبلغ/تاريخ). */
    fun parseRow(entry: SmsEntry): VisaMonthRow? {
        if (entry.body.isBlank()) return null
        if (entry.dt <= 0L) return null
        val tx = SmsParser.parse(entry.body)
        val amount = tx.amount ?: return null
        if (amount <= 0.0) return null
        return VisaMonthRow(
            amount = abs(amount),
            type = classify(entry.body, tx.type),
            account = tx.account.orEmpty(),
            merchant = tx.merchant.orEmpty(),
            dateTime = fmt(entry.dt),
            stamp = entry.dt,
            sender = entry.addr.trim().ifEmpty { UNKNOWN_SENDER },
            body = entry.body,
            currency = tx.currency.orEmpty()
        )
    }

    /**
     * صفوف البطاقة كلها من الرسايل: مفلترة على حساب البطاقة ومرتبة الأحدث أولًا.
     * الرسايل اللي مش عمليات (بلا مبلغ) تُتجاهل.
     */
    fun rowsForCard(entries: List<SmsEntry>, accountNo: String?): List<VisaMonthRow> {
        val out = ArrayList<VisaMonthRow>()
        for (e in entries) {
            if (!matchesAccount(e.body, accountNo)) continue
            val row = parseRow(e) ?: continue
            out.add(row)
        }
        return out.sortedByDescending { it.stamp }
    }

    /** تجميع الصفوف حسب مفتاح الشهر yyyy-MM (المفاتيح مرتّبة تصاعديًا). */
    fun groupByMonth(entries: List<SmsEntry>, accountNo: String?): Map<String, List<VisaMonthRow>> {
        val tree = TreeMap<String, MutableList<VisaMonthRow>>()
        for (row in rowsForCard(entries, accountNo)) {
            val key = monthKeyOf(row.stamp)
            if (key.isEmpty()) continue
            tree.getOrPut(key) { ArrayList() }.add(row)
        }
        val out = LinkedHashMap<String, List<VisaMonthRow>>()
        for ((k, v) in tree) out[k] = v
        return out
    }

    /** أشهر البطاقة المتاحة (المفاتيح اللي فيها عمليات) مرتّبة تصاعديًا. */
    fun months(entries: List<SmsEntry>, accountNo: String?): List<String> =
        groupByMonth(entries, accountNo).keys.toList()

    fun rowsForMonth(entries: List<SmsEntry>, accountNo: String?, monthKey: String): List<VisaMonthRow> =
        groupByMonth(entries, accountNo)[monthKey].orEmpty()

    // ─── المجاميع ───

    fun debitTotal(rows: List<VisaMonthRow>): Double {
        var sum = 0.0
        for (r in rows) if (r.isDebit) sum += abs(r.amount)
        return sum
    }

    fun creditTotal(rows: List<VisaMonthRow>): Double {
        var sum = 0.0
        for (r in rows) if (r.isCredit) sum += abs(r.amount)
        return sum
    }

    /** ملخص مجموعة صفوف: إجمالي الخصم والإضافة وعدد غير المحدد. */
    fun summarize(key: String, rows: List<VisaMonthRow>): MonthSummary {
        var debit = 0.0
        var credit = 0.0
        var unknown = 0
        for (r in rows) {
            when {
                r.isDebit -> debit += abs(r.amount)
                r.isCredit -> credit += abs(r.amount)
                else -> unknown++
            }
        }
        return MonthSummary(
            key = key,
            rows = rows,
            debit = debit,
            credit = credit,
            unknownCount = unknown
        )
    }

    /** ملخص الشهر من الرسايل مباشرة (فلترة الحساب + تجميع الشهر + المجاميع). */
    fun monthSummary(entries: List<SmsEntry>, accountNo: String?, monthKey: String): MonthSummary =
        summarize(monthKey, rowsForMonth(entries, accountNo, monthKey))

    // ─── المديونية وصندوقها (نظير VisaMonthStore.debt / sum والقديم visaDebtF) ───

    /**
     * مديونية شهر معيّن من خريطة رسايل المديونية (مفتاح yyyy-MM → القيمة سالبة).
     * null لو مفيش رسالة مديونية للشهر (القديم كان يرجّع NaN في نفس الحالة).
     * نفس حساب BankAhliEngine.latestDebt: القيمة سالبة لأن الرسالة تعرضها موجبة.
     */
    fun debtForMonth(debtByMonth: Map<String, Double>, monthKey: String): Double? {
        val v = debtByMonth[monthKey] ?: return null
        return if (v.isNaN()) null else v
    }

    /**
     * الرصيد الحالي للفيزا في الشهر = المديونية + صافي حركات الشهر (إضافة - خصم).
     * نفس القديم (BankAhliActivity: showCur):
     * - فيه مديونية → مديونية + صافي الحركات
     * - مفيش مديونية وفيه حركات → صافي الحركات وحدها
     * - مفيش الاتنين → null (الخانة تعرض «—»)
     */
    fun currentBalance(debt: Double?, monthNet: Double, hasMonthRows: Boolean): Double? = when {
        debt != null -> debt + monthNet
        hasMonthRows -> monthNet
        else -> null
    }

    /** نص صندوق المديونية: القيمة كما هي (سالبة) أو «—» لو مفيش رسالة مديونية للشهر. */
    fun debtText(debt: Double?): String =
        if (debt == null) "—" else formatMoney(debt)

    /** نص الرصيد الحالي: القيمة أو «—» لو مفيش أي بيانات للشهر. */
    fun balanceText(balance: Double?): String =
        if (balance == null) "—" else formatMoney(balance)

    // ─── تصنيف الرسايل حسب المرسل (إعدادات قديمة: SettingsActivity.loadTable) ───

    /** عدد الرسايل لكل مرسل، مرتّب تنازليًا بالعدد ثم أبجديًا باسم المرسل. */
    fun senderCounts(entries: List<SmsEntry>): List<SenderCount> {
        val counts = HashMap<String, Int>()
        for (e in entries) {
            val addr = e.addr.trim().ifEmpty { UNKNOWN_SENDER }
            counts[addr] = (counts[addr] ?: 0) + 1
        }
        return counts.entries
            .map { SenderCount(it.key, it.value) }
            .sortedWith(compareByDescending<SenderCount> { it.count }.thenBy { it.sender })
    }

    fun totalMessages(entries: List<SmsEntry>): Int = entries.size

    // ─── معرّفات التخزين الدائم (جدول visa_month_ops) ───

    /** معرّف ثابت لعملية محفوظة = cardId + monthKey + stamp + type. */
    fun toEntityId(cardId: String, monthKey: String, stamp: Long, type: String): String =
        "$cardId|$monthKey|$stamp|$type"

    /** معرّف ثابت لصف حي (الشهر يُشتق من الطابع الزمني). */
    fun rowEntityId(cardId: String, row: VisaMonthRow): String =
        toEntityId(cardId, monthKeyOf(row.stamp), row.stamp, row.type)
}
