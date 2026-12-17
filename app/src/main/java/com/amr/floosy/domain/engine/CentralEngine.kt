package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.SalaryPost
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * محرك البنك المركزي — نسخة Kotlin نقية من CentralBankActivity / CentralSalary /
 * DateTimeUi / CentralManRulesUi القديمة. بدون أي اعتماديات أندرويد حتى يسهل اختباره.
 */
object CentralEngine {

    const val FMT = "yyyy-MM-dd HH:mm"
    const val SAL_FMT = "dd-MM-yyyy HH:mm"
    const val OPENING_SCOPE = "central"
    const val KIND_DEDUCT = "خصم"
    const val KIND_ADD = "اضافة"
    const val SALARY_TYPE = "المرتب"

    val MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val PARSE_FORMATS = arrayOf(
        FMT, "yyyy-MM-dd", SAL_FMT, "dd-MM-yyyy", "dd-MM"
    )

    /** شهر مرجعي: السنة + الشهر بصفر-الأساس (0 = يناير). */
    data class MonthRef(val year: Int, val month: Int)

    /** صف في جدول عمليات الشهر. */
    data class CentralOpRow(
        val amount: Double,
        val type: String,
        val dateTime: String,
        val stamp: Long,
        val purpose: String = "",
        val isSalary: Boolean = false
    )

    /** ملخص الشهر: الصفوف + الرصيد السابق + الإجمالي + حالة المرتب. */
    data class CentralMonthSummary(
        val ref: MonthRef,
        val rows: List<CentralOpRow>,
        val manualSum: Double,
        val salarySum: Double,
        val previous: Double,
        val total: Double,
        val hasSalary: Boolean
    ) {
        val salaryMissing: Boolean get() = !hasSalary
    }

    // ─── أدوات التاريخ ───

    /** التخزين على سطر واحد بمسافة فاصلة بين التاريخ والساعة. */
    fun flat(s: String?): String = s?.replace("\n", " ")?.trim().orEmpty()

    fun fmt(t: Long, f: String = FMT): String =
        SimpleDateFormat(f, Locale.US).format(Date(t))

    fun now(): String = fmt(System.currentTimeMillis(), FMT)

    /** تحليل مرن يقبل الصيغ مع الساعة وبدونها؛ يرجع 0 عند الفشل. */
    fun parseDate(dt: String?): Long {
        val s = flat(dt)
        if (s.isEmpty()) return 0L
        for (f in PARSE_FORMATS) {
            try {
                val sf = SimpleDateFormat(f, Locale.US)
                sf.isLenient = false
                val pp = ParsePosition(0)
                val d = sf.parse(s, pp)
                // يجب استهلاك النص بالكامل؛ نرفض أي زيادة بعد التاريخ
                if (d != null && pp.index == s.length) return d.time
            } catch (_: Exception) {
                // نجرب الصيغة التالية
            }
        }
        return 0L
    }

    /** عرض سطر واحد: التاريخ · الساعة. */
    fun oneLine(dt: String?): String {
        val s = flat(dt)
        val i = s.indexOf(' ')
        if (i <= 0) return s
        return s.substring(0, i) + " · " + s.substring(i + 1).trim()
    }

    /** عرض على سطرين: التاريخ فوق والساعة تحت. */
    fun twoLines(dt: String?): String {
        val s = flat(dt)
        val i = s.indexOf(' ')
        if (i <= 0) return s
        return s.substring(0, i) + "\n" + s.substring(i + 1).trim()
    }

    // ─── حساب الشهور ───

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

    fun parseMonthKey(key: String?): MonthRef? {
        if (key == null) return null
        val p = key.trim().split("-")
        if (p.size < 2) return null
        return try {
            val y = p[0].toInt()
            val m = p[1].toInt()
            if (m < 1 || m > 12) null else MonthRef(y, m - 1)
        } catch (_: Exception) {
            null
        }
    }

    /** أول لحظة في الشهر (منتصف الليل). */
    fun monthStart(ref: MonthRef): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(ref.year, ref.month, 1, 0, 0, 0)
        return c.timeInMillis
    }

    /** لحظة الشهر (سنة، شهر بصفر-الأساس) من طابع زمني. */
    fun inMonth(t: Long, ref: MonthRef): Boolean {
        if (t <= 0L) return false
        val c = Calendar.getInstance()
        c.timeInMillis = t
        return c.get(Calendar.YEAR) == ref.year && c.get(Calendar.MONTH) == ref.month
    }

    /** لحظة الحركة: تُقرأ من التاريخ، وإن فشل التحليل نستخدم الختم المحفوظ. */
    fun manualStamp(m: CentralManual): Long {
        val t = parseDate(m.dateTime)
        return if (t > 0L) t else m.stamp
    }

    // ─── الأرقام ───

    /** توحيد الأرقام العربية والفارسية وفواصلها إلى ما يقبله toDoubleOrNull. */
    fun normNum(s: String?): String {
        if (s == null) return ""
        val b = StringBuilder(s.length)
        for (ch in s) {
            when {
                ch in '٠'..'٩' -> b.append(('0'.code + (ch.code - '٠'.code)).toChar())
                ch in '۰'..'۹' -> b.append(('0'.code + (ch.code - '۰'.code)).toChar())
                ch == '٫' -> b.append('.')
                ch == '٬' || ch == '،' -> b.append(',')
                else -> b.append(ch)
            }
        }
        return b.toString().replace(",", "")
    }

    fun parseAmount(s: String?): Double? {
        val n = normNum(s?.trim()).trim()
        if (n.isEmpty()) return null
        return n.toDoubleOrNull()
    }

    fun formatMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)

    fun isSalaryType(type: String?): Boolean =
        type != null && (type.contains("المرتب") || type == "مرتب")

    // ─── الحركات اليدوية ───

    /** مجموع الحركات اليدوية لشهر معيّن (بدون المرتب اليدوي). */
    fun sumForMonth(manuals: List<CentralManual>, ref: MonthRef): Double {
        var sum = 0.0
        for (m in manuals) {
            if (isSalaryType(m.purpose)) continue
            if (inMonth(manualStamp(m), ref)) sum += m.amount
        }
        return sum
    }

    // ─── المرتب ───

    /** أول مرتب مسجّل في الشهر (طابع زمني)، أو صفر إن لم يوجد. */
    fun salaryStamp(posts: List<SalaryPost>, ref: MonthRef): Long {
        var best = 0L
        for (p in posts) {
            val t = parseDate(p.dateTime)
            if (t <= 0L || !inMonth(t, ref)) continue
            if (best == 0L || t < best) best = t
        }
        return best
    }

    /** يوم مرتب الشهر كنص، أو "—" إن لم يُسجّل. */
    fun salaryDay(posts: List<SalaryPost>, ref: MonthRef): String {
        val t = salaryStamp(posts, ref)
        if (t <= 0L) return "—"
        val c = Calendar.getInstance()
        c.timeInMillis = t
        return c.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun hasSalary(posts: List<SalaryPost>, ref: MonthRef): Boolean =
        salaryStamp(posts, ref) > 0L

    // ─── صفوف الشهر ───

    /**
     * صفوف جدول الشهر: الحركات اليدوية + المرتبات المسجلة.
     * الترتيب: الأحدث أولاً والمرتب في الآخر — كما في CentralBankActivity.sortOps.
     */
    fun monthRows(
        manuals: List<CentralManual>,
        posts: List<SalaryPost>,
        ref: MonthRef,
        start: Long = 0L
    ): List<CentralOpRow> {
        val out = ArrayList<CentralOpRow>()
        for (m in manuals) {
            if (isSalaryType(m.purpose)) continue
            val t = manualStamp(m)
            if (t <= 0L || !inMonth(t, ref)) continue
            if (start > 0L && t < start) continue
            val purpose = m.purpose.trim()
            out.add(
                CentralOpRow(
                    amount = m.amount,
                    type = purpose.ifEmpty { "يدوي" },
                    dateTime = m.dateTime,
                    stamp = t,
                    purpose = purpose
                )
            )
        }
        for (p in posts) {
            val t = parseDate(p.dateTime)
            if (t <= 0L || !inMonth(t, ref)) continue
            if (start > 0L && t < start) continue
            out.add(
                CentralOpRow(
                    amount = p.amount,
                    type = SALARY_TYPE,
                    dateTime = p.dateTime,
                    stamp = t,
                    purpose = SALARY_TYPE,
                    isSalary = true
                )
            )
        }
        return out.sortedWith(
            compareBy<CentralOpRow> { it.isSalary }.thenByDescending { it.stamp }
        )
    }

    /**
     * دمج الرصيد الافتتاحي: الافتتاحي + كل الحركات التي قبل بداية الشهر،
     * على ألا تُحسب أي حركة أقدم من تاريخ بدء الاحتساب (start) إن كان محددًا.
     */
    fun previousBalance(
        manuals: List<CentralManual>,
        ref: MonthRef,
        opening: Double = 0.0,
        start: Long = 0L,
        posts: List<SalaryPost> = emptyList()
    ): Double {
        val ms = monthStart(ref)
        var sum = opening
        for (m in manuals) {
            if (isSalaryType(m.purpose)) continue
            val t = manualStamp(m)
            if (t <= 0L || t >= ms) continue
            if (start > 0L && t < start) continue
            sum += m.amount
        }
        for (p in posts) {
            val t = parseDate(p.dateTime)
            if (t <= 0L || t >= ms) continue
            if (start > 0L && t < start) continue
            sum += p.amount
        }
        return sum
    }

    /** ملخص الشهر كامل: الصفوف، الرصيد السابق، الإجمالي، وحالة المرتب. */
    fun monthSummary(
        manuals: List<CentralManual>,
        posts: List<SalaryPost>,
        ref: MonthRef,
        opening: Double = 0.0,
        start: Long = 0L
    ): CentralMonthSummary {
        val rows = monthRows(manuals, posts, ref, start)
        var manualSum = 0.0
        var salarySum = 0.0
        for (r in rows) {
            if (r.isSalary) salarySum += r.amount else manualSum += r.amount
        }
        val prev = previousBalance(manuals, ref, opening, start, posts)
        return CentralMonthSummary(
            ref = ref,
            rows = rows,
            manualSum = manualSum,
            salarySum = salarySum,
            previous = prev,
            total = prev + manualSum + salarySum,
            hasSalary = hasSalary(posts, ref)
        )
    }
}
