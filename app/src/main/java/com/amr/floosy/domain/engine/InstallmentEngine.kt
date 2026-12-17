package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.InstallmentPlan
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * محرك التقسيط — نسخة Kotlin نقية من InstallmentEngine.java القديم.
 * بدون أي اعتماديات أندرويد حتى يسهل اختباره على JVM.
 */
object InstallmentEngine {

    const val FMT = "yyyy-MM-dd HH:mm"
    const val SAL_FMT = "dd-MM-yyyy HH:mm"

    val MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val PARSE_FORMATS = arrayOf(
        FMT, "yyyy-MM-dd", SAL_FMT, "dd-MM-yyyy", "dd-MM"
    )

    private val DDMM_REGEX = Regex("^\\d{2}-\\d{2}$")

    // ─── أدوات التاريخ ───

    /** التخزين على سطر واحد بمسافة فاصلة بين التاريخ والساعة. */
    fun flat(s: String?): String = s?.replace("\n", " ")?.trim().orEmpty()

    fun fmt(t: Long, f: String = FMT): String =
        SimpleDateFormat(f, Locale.US).format(Date(t))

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

    /** يوم الاستحقاق: لو التاريخ بدون ساعة نعتبره منتصف اليوم (12:00). */
    fun parseDay(d: String?): Long {
        var t = parseDate(d)
        if (t > 0L && d != null && !flat(d).contains(" ")) t += 12L * 3600L * 1000L
        return t
    }

    // وقت أول قسط يتورث للأقساط التالية — الساعة مش جزء من تاريخ الاستحقاق
    private fun timeOf(d: String?): IntArray {
        try {
            val p = flat(d).split(" ")
            if (p.size > 1) {
                val hm = p[1].split(":")
                return intArrayOf(
                    hm[0].trim().toInt(),
                    hm[1].trim().toInt()
                )
            }
        } catch (_: Exception) {
            // الافتراضي 12:00
        }
        return intArrayOf(12, 0)
    }

    fun dayStr(t: Long): String = fmt(t, FMT)

    fun nowYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** الشهر بصفر-الأساس (0 = يناير). */
    fun nowMonth(): Int = Calendar.getInstance().get(Calendar.MONTH)

    fun monthLabel(month: Int): String =
        if (month in MONTHS.indices) MONTHS[month] else ""

    // ─── خصائص الخطة ───

    fun isSalaryMode(plan: InstallmentPlan?): Boolean =
        plan != null && plan.dueMode.contains("مرتب")

    fun isDeclining(plan: InstallmentPlan?): Boolean =
        plan != null && plan.kind.contains("متناقص")

    /** قيمة القسط k: الثابت كما هو، والمتناقص ينقص بقيمة التناقص ويقف عند صفر. */
    fun amountAt(plan: InstallmentPlan, k: Int): Double {
        val sgn = if (plan.amount < 0) -1.0 else 1.0
        if (!isDeclining(plan)) return sgn * kotlin.math.abs(plan.amount)
        var v = kotlin.math.abs(plan.amount) - k * kotlin.math.abs(plan.rate)
        if (v < 0) v = 0.0
        return sgn * v
    }

    fun typeAt(plan: InstallmentPlan, k: Int): String = "قسط ${k + 1} من ${plan.count}"

    // ─── تاريخ المرتب ───

    /**
     * قراءة يوم مرتب شهر معيّن من قائمة تواريخ المرتب (SalaryPost.dateTime).
     * الصيغة القديمة dd-MM تُكمّل بسنة العرض الحالية.
     */
    fun salaryStamp(
        salaryPostDates: List<String>,
        year: Int,
        monthIndex: Int
    ): Long {
        for (raw in salaryPostDates) {
            var s = flat(raw)
            if (s.isEmpty()) continue
            if (DDMM_REGEX.matches(s)) {
                s = "$s-$year 12:00"
            } else if (!s.contains(" ")) {
                s = "$s 12:00"
            }
            val t = parseDate(s)
            if (t <= 0L) continue
            val cal = Calendar.getInstance()
            cal.timeInMillis = t
            if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthIndex) {
                return t
            }
        }
        return 0L
    }

    /** اسم يوم مرتب شهر (يوم الشهر فقط) أو "—" إن لم يكن مسجلاً. */
    fun salaryDayLabel(salaryPostDates: List<String>, year: Int, monthIndex: Int): String {
        val st = salaryStamp(salaryPostDates, year, monthIndex)
        if (st <= 0L) return "—"
        val cal = Calendar.getInstance()
        cal.timeInMillis = st
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    // ─── موعد الاستحقاق ───

    /**
     * موعد القسط k: الأول بتاريخه المحفوظ، والباقي شهريًا يوم الاستحقاق
     * أو يوم المرتب لو الخطة مرتبطة بالمرتب.
     */
    fun dueDate(
        plan: InstallmentPlan,
        k: Int,
        salaryPostDates: List<String> = emptyList()
    ): Long {
        if (k <= 0) return parseDay(plan.firstDate)
        val f = parseDay(plan.firstDate)
        // تاريخ غير صالح => 0 فيتجاهل القسط
        if (f <= 0L) return 0L
        val c = Calendar.getInstance()
        c.timeInMillis = f
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.add(Calendar.MONTH, k)
        val yy = c.get(Calendar.YEAR)
        val mm = c.get(Calendar.MONTH)
        if (isSalaryMode(plan)) {
            val st = salaryStamp(salaryPostDates, yy, mm)
            if (st > 0L) {
                // ساعة أول قسط تُستخدم مع كل تواريخ المرتب
                val hm = timeOf(plan.firstDate)
                val sc = Calendar.getInstance()
                sc.timeInMillis = st
                sc.set(Calendar.HOUR_OF_DAY, hm[0])
                sc.set(Calendar.MINUTE, hm[1])
                sc.set(Calendar.SECOND, 0)
                sc.set(Calendar.MILLISECOND, 0)
                return sc.timeInMillis
            }
            // لحد ما يوم المرتب يتسجل القسط يتأجل بدل ما ينزل في تاريخ غلط
            return 0L
        }
        val hm = timeOf(plan.firstDate)
        val max = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dd = if (plan.dueDay < 1) 1 else kotlin.math.min(plan.dueDay, max)
        c.set(Calendar.DAY_OF_MONTH, dd)
        c.set(Calendar.HOUR_OF_DAY, hm[0])
        c.set(Calendar.MINUTE, hm[1])
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /** موعد القسط القادم غير المسدد؛ أو 0 لو خلصت الخطة أو بدون تاريخ. */
    fun nextDue(plan: InstallmentPlan, salaryPostDates: List<String> = emptyList()): Long {
        if (plan.count <= 0 || plan.posted >= plan.count) return 0L
        return dueDate(plan, maxOf(plan.posted, 0), salaryPostDates)
    }

    /** المتبقي على الخطة: مجموع الأقساط غير المرحّلة. */
    fun remaining(plan: InstallmentPlan): Double {
        var v = 0.0
        for (k in maxOf(0, plan.posted) until plan.count) v += amountAt(plan, k)
        return v
    }

    // ─── الشهور الناقصة من جدول المرتب ───

    /** الشهور الناقصة اللي بتمنع تنزيل الأقساط — لحد الشهر الحالي بس. */
    fun salaryGaps(
        plans: List<InstallmentPlan>,
        salaryPostDates: List<String>,
        nowYear: Int,
        nowMonth: Int
    ): List<String> {
        val out = LinkedHashSet<String>()
        for (plan in plans) {
            if (!isSalaryMode(plan)) continue
            val f = parseDay(plan.firstDate)
            if (f <= 0L) continue
            for (k in maxOf(plan.posted, 1) until plan.count) {
                val c = Calendar.getInstance()
                c.timeInMillis = f
                c.set(Calendar.DAY_OF_MONTH, 1)
                c.add(Calendar.MONTH, k)
                val yy = c.get(Calendar.YEAR)
                val mm = c.get(Calendar.MONTH)
                if (yy > nowYear || (yy == nowYear && mm > nowMonth)) break
                if (salaryStamp(salaryPostDates, yy, mm) <= 0L) {
                    out.add("${MONTHS[mm]} $yy")
                }
            }
        }
        return out.toList()
    }

    /** الرسالة بتضيف الشهور الناقصة لتنبيه تسجيل الجدول. */
    fun gapsMsg(gaps: List<String>?): String {
        if (gaps.isNullOrEmpty()) return ""
        val b = StringBuilder("برجاء اكمال تسجيل جدول المرتب اولا")
        gaps.forEachIndexed { i, g ->
            b.append(if (i == 0) " (" else "، ").append(g)
        }
        b.append(")")
        return b.toString()
    }

    // ─── ترحيل الأقساط المستحقة ───

    /**
     * يرجع الخطط اللي محتاجة تحديث بعد ما ينزّل الأقساط المستحقة (due <= today).
     * الخطة اللي مفيش فيها تغيير مش بترجع.
     */
    fun settle(
        plans: List<InstallmentPlan>,
        salaryPostDates: List<String> = emptyList(),
        today: Long = System.currentTimeMillis()
    ): List<InstallmentPlan> {
        val changed = ArrayList<InstallmentPlan>()
        for (plan in plans) {
            var posted = plan.posted
            while (posted < plan.count) {
                val due = dueDate(plan, posted, salaryPostDates)
                if (due <= 0L || due > today) break
                posted++
            }
            if (posted != plan.posted) changed.add(plan.copy(posted = posted))
        }
        return changed
    }

    /** الخطة بعد إعادة المعالجة: من أول قسط (posted = 0). */
    fun reprocessed(plan: InstallmentPlan): InstallmentPlan = plan.copy(posted = 0)

    /** ترتيب الخطط من الأحدث تاريخًا للأقدم — زي كارت التقسيط القديم. */
    fun sortedByFirstDate(plans: List<InstallmentPlan>): List<InstallmentPlan> =
        plans.sortedByDescending { parseDate(it.firstDate) }
}
