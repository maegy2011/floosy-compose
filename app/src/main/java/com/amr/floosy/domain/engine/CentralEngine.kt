package com.amr.floosy.domain.engine

import com.amr.floosy.data.sms.SmsRuleMatcher
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.InstallmentPosted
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
    /** مالك خطط الأقساط الخاصة بالمركزي — نفس مفتاح InstallmentStore القديم. */
    const val CENTRAL_OWNER = "C_main"

    val MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val PARSE_FORMATS = arrayOf(
        FMT, "yyyy-MM-dd", SAL_FMT, "dd-MM-yyyy", "dd-MM"
    )

    /** شهر مرجعي: السنة + الشهر بصفر-الأساس (0 = يناير). */
    data class MonthRef(val year: Int, val month: Int)

    /** رسالة خام كما يقرأها SmsReader — نوع مستقل حتى يظل المحرك بلا اعتماديات أندرويد. */
    data class SmsMsg(
        val addr: String,
        val body: String,
        val stamp: Long
    )

    /** صف في جدول عمليات الشهر. */
    data class CentralOpRow(
        val amount: Double,
        val type: String,
        val dateTime: String,
        val stamp: Long,
        val purpose: String = "",
        val isSalary: Boolean = false,
        val sender: String = "",
        val account: String = "",
        val body: String = "",
        val error: Boolean = false,
        val isInstallment: Boolean = false
    )

    /** ملخص الشهر: الصفوف + الرصيد السابق + الإجمالي + حالة المرتب. */
    data class CentralMonthSummary(
        val ref: MonthRef,
        val rows: List<CentralOpRow>,
        val manualSum: Double,
        val salarySum: Double,
        val previous: Double,
        val total: Double,
        val hasSalary: Boolean,
        val firstMonth: Boolean = false,
        val currentMonth: Boolean = false
    ) {
        val salaryMissing: Boolean get() = !hasSalary
        /** تسمية خانة الرصيد السابق: افتتاحي في أول شهر، وسابق بعده. */
        val previousLabel: String get() = if (firstMonth) "الرصيد الافتتاحي" else "الرصيد السابق"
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

    /**
     * تنبيه موعد تسجيل المرتب — نظير CentralSalary.needMonth القديم:
     * جدول مرتب السنة الحالية 12 صفاً (شهر/تاريخ/مبلغ). نبحث عن الصف اللي تاريخه
     * (يوم-شهر) يطابق تاريخ اليوم ومبلغه لسه فاضي (لم يُسجَّل) فنرجع اسم شهره،
     * وإلا null. في نموذج Kotlin الجدول مبني من سجلات SalaryPost فالصف الفاضي
     * مبلغه يظهر كسجل بمبلغ صفر وتاريخ محفوظ (نفس مفهوم «شهر معلّق»).
     */
    fun needMonth(posts: List<SalaryPost>, now: Long = System.currentTimeMillis()): String? {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        val year = cal.get(Calendar.YEAR)
        val todayKey = String.format(
            Locale.US, "%02d-%02d",
            cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1
        )
        for (i in 0..11) {
            val ref = MonthRef(year, i)
            val post = posts.firstOrNull { p ->
                val t = parseDate(p.dateTime)
                t > 0L && inMonth(t, ref)
            } ?: continue
            // المبلغ المسجل يعني المرتب اتسجل خلاص → مش مطلوب
            if (post.amount != 0.0) continue
            val t = parseDate(post.dateTime)
            val c = Calendar.getInstance()
            c.timeInMillis = t
            val key = String.format(
                Locale.US, "%02d-%02d",
                c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1
            )
            if (key == todayKey) return MONTHS[i]
        }
        return null
    }

    // ─── الرسايل والقواعد ───

    private val P_AMOUNT = Regex("(?:بمبلغ|مبلغ|بقيمة|بمقدار)\\s*([\\d,]+(?:\\.\\d+)?)")
    private val P_CURRENCY = Regex("([\\d,]+(?:\\.\\d+)?)\\s*(?:EGP|جم|جنيه|ج\\.م)")
    private val P_ANY = Regex("[\\d,]+(?:\\.\\d+)?")

    /** تحويل الأرقام العربية والفارسية والفواصل إلى الغربية قبل استخراج المبلغ. */
    fun toWestern(s: String?): String {
        if (s == null) return ""
        val b = StringBuilder(s.length)
        for (ch in s) {
            when {
                ch in '٠'..'٩' -> b.append(('0'.code + (ch.code - '٠'.code)).toChar())
                ch in '۰'..'۹' -> b.append(('0'.code + (ch.code - '۰'.code)).toChar())
                ch == '٫' -> b.append('.')
                ch == '٬' -> Unit
                else -> b.append(ch)
            }
        }
        return b.toString()
    }

    /** استخراج المبلغ: أول رقم يلي كلمة مبلغ أو يسبق جنيه/EGP وإلا أول رقم. */
    fun amountOf(body: String?): Double {
        if (body == null) return 0.0
        val b = toWestern(body)
        fun parse(g: String): Double? = g.replace(",", "").toDoubleOrNull()
        P_AMOUNT.find(b)?.groupValues?.getOrNull(1)?.let { g ->
            parse(g)?.let { return it }
        }
        P_CURRENCY.find(b)?.groupValues?.getOrNull(1)?.let { g ->
            parse(g)?.let { return it }
        }
        P_ANY.find(b)?.value?.let { g ->
            parse(g)?.let { return it }
        }
        return 0.0
    }

    /** استخراج رقم الحساب من صيغتي ****1234 و«حساب ... 1234». */
    fun accountOf(body: String?): String {
        if (body == null) return ""
        Regex("\\*{2,}\\s*(\\d{3,4})").find(body)?.let { return it.groupValues[1] }
        Regex("حساب[^\\d]{0,12}(\\d{3,4})").find(body)?.let { return it.groupValues[1] }
        return ""
    }

    /** مطابقة نص قاعدة رسالة بنفس منطق SmsRuleMatcher/CentralMatch. */
    fun matchesRule(ruleText: String?, body: String?): Boolean =
        SmsRuleMatcher.matches(ruleText, body)

    /**
     * مطابقة رسائل النطاق على قواعد المركزي: رسالة بلا مطابقة تُهمل،
     * وبأكثر من قاعدة مطابقة تظهر صف خطأ أحمر بنص الرسالة، وبقاعدة واحدة
     * صف عملية بإشارة «خصم» سالبة و«إضافة» موجبة.
     */
    fun smsOps(rules: List<CentralRule>, messages: List<SmsMsg>): List<CentralOpRow> {
        if (rules.isEmpty()) return emptyList()
        val fmt = java.text.SimpleDateFormat(FMT, Locale.US)
        val out = ArrayList<CentralOpRow>()
        for (m in messages) {
            val hits = rules.filter { matchesRule(it.text, m.body) }
            if (hits.isEmpty()) continue
            val sender = m.addr.ifBlank { "—" }
            val dt = fmt.format(Date(m.stamp))
            if (hits.size > 1) {
                out.add(
                    CentralOpRow(
                        amount = 0.0,
                        type = "—",
                        dateTime = dt,
                        stamp = m.stamp,
                        purpose = "—",
                        sender = sender,
                        account = accountOf(m.body),
                        body = m.body,
                        error = true
                    )
                )
            } else {
                val rule = hits[0]
                var am = amountOf(m.body)
                if (rule.kind.contains("خصم")) am = -am
                out.add(
                    CentralOpRow(
                        amount = am,
                        type = rule.kind,
                        dateTime = dt,
                        stamp = m.stamp,
                        purpose = rule.kind,
                        sender = sender,
                        account = accountOf(m.body),
                        body = m.body
                    )
                )
            }
        }
        return out
    }

    /** صفوف الأقساط المنزلة في نطاق المركزي (InstallmentPosted). */
    fun postedRows(
        posted: List<InstallmentPosted>,
        plans: List<InstallmentPlan> = emptyList()
    ): List<CentralOpRow> {
        val byId = plans.associateBy { it.id }
        val out = ArrayList<CentralOpRow>()
        for (p in posted) {
            val t = if (p.stamp > 0L) p.stamp else parseDate(p.dateTime)
            if (t <= 0L) continue
            val plan = byId[p.planId]
            val label = "قسط ${p.seq}"
            val nm = plan?.name?.trim().orEmpty()
            val type = if (nm.isEmpty()) label else "$nm — $label"
            out.add(
                CentralOpRow(
                    amount = p.amount,
                    type = type,
                    dateTime = p.dateTime.ifBlank { fmt(t, FMT) },
                    stamp = t,
                    purpose = type,
                    sender = "قسط",
                    isInstallment = true
                )
            )
        }
        return out
    }

    /**
     * الرصيد اللحظي للمركزي (نظير RequestMinStore.currentBalance القديمة):
     * قفل آخر مرتب مسجّل + المرتبات + الحركات اليدوية غير المرتب + الأقساط المنزلة
     * + عمليات رسائل المركزي، كل واحدة داخل فترتها الزمنية حتى الآن.
     */
    fun currentBalance(
        manuals: List<CentralManual>,
        salaryPosts: List<SalaryPost>,
        posted: List<InstallmentPosted>,
        smsRows: List<CentralOpRow>,
        now: Long = System.currentTimeMillis()
    ): Double {
        val posts = salaryPosts.mapNotNull { p ->
            val t = parseDate(p.dateTime)
            if (t > 0L) p to t else null
        }.sortedBy { it.second }
        if (posts.isEmpty()) return 0.0
        var idx = -1
        for (i in posts.indices) {
            if (posts[i].second <= now) idx = i else break
        }
        if (idx < 0) return 0.0
        var closing = 0.0
        for (i in 0..idx) {
            val st = posts[i].second
            var en = if (i + 1 < posts.size) posts[i + 1].second - 1000L else now
            if (en > now) en = now
            if (en < st) continue
            var sum = posts[i].first.amount
            for (m in manuals) {
                if (isSalaryType(m.purpose)) continue
                val dd = parseDate(m.dateTime)
                if (dd < st || dd > en) continue
                sum += m.amount
            }
            for (p in posted) {
                val dd = parseDate(p.dateTime)
                if (dd < st || dd > en) continue
                sum += p.amount
            }
            for (row in smsRows) {
                if (row.error) continue
                if (row.stamp < st || row.stamp > en) continue
                sum += row.amount
            }
            closing += sum
        }
        return closing
    }

    /** عدّاد معاينة القاعدة: (المطابق، القريب غير المطابق) من نصوص الرسايل. */
    fun rulePreview(ruleText: String?, bodies: List<String>): Pair<Int, Int> =
        SmsRuleMatcher.previewCount(ruleText, bodies) to
            SmsRuleMatcher.previewNearCount(ruleText, bodies)

    /** هل تنبيه الرصيد يخص نطاق المركزي؟ (مطابقة الاسم أو المعرّف القديم). */
    fun isCentralAlertBank(bank: String?): Boolean {
        val b = bank?.trim().orEmpty()
        if (b.isEmpty()) return false
        return b == "central" || b == "المركزي" || b == "المركزى" ||
            b == "البنك المركزي المصري" || b.contains("مركزي")
    }

    /** هل تحقق شرط التنبيه عند الرصيد الحالي؟ (موجب = تحت الحد، سالب = فوقه). */
    fun alertHit(alert: BalanceAlert, balance: Double): Boolean =
        if (alert.amount >= 0) balance < alert.amount else balance > -alert.amount

    // ─── صفوف الشهر ───

    /**
     * صفوف جدول الشهر: الحركات اليدوية + المرتبات المسجلة.
     * الترتيب: الأحدث أولاً والمرتب في الآخر — كما في CentralBankActivity.sortOps.
     */
    fun monthRows(
        manuals: List<CentralManual>,
        posts: List<SalaryPost>,
        ref: MonthRef,
        start: Long = 0L,
        extras: List<CentralOpRow> = emptyList()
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
        for (e in extras) {
            if (e.stamp <= 0L || !inMonth(e.stamp, ref)) continue
            if (start > 0L && e.stamp < start) continue
            out.add(e)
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
        posts: List<SalaryPost> = emptyList(),
        extras: List<CentralOpRow> = emptyList()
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
        for (e in extras) {
            val t = e.stamp
            if (t <= 0L || t >= ms) continue
            if (start > 0L && t < start) continue
            sum += e.amount
        }
        return sum
    }

    /** ملخص الشهر كامل: الصفوف، الرصيد السابق، الإجمالي، وحالة المرتب. */
    fun monthSummary(
        manuals: List<CentralManual>,
        posts: List<SalaryPost>,
        ref: MonthRef,
        opening: Double = 0.0,
        start: Long = 0L,
        extras: List<CentralOpRow> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): CentralMonthSummary {
        val rows = monthRows(manuals, posts, ref, start, extras)
        var manualSum = 0.0
        var salarySum = 0.0
        for (r in rows) {
            if (r.isSalary) salarySum += r.amount else manualSum += r.amount
        }
        val prev = previousBalance(manuals, ref, opening, start, posts, extras)
        val refIdx = ref.year * 12 + ref.month
        val firstIdx = firstDataMonthIndex(manuals, posts, extras, start)
        val firstMonth = firstIdx == null || refIdx <= firstIdx
        val cur = currentMonth(now)
        return CentralMonthSummary(
            ref = ref,
            rows = rows,
            manualSum = manualSum,
            salarySum = salarySum,
            previous = prev,
            total = prev + manualSum + salarySum,
            hasSalary = hasSalary(posts, ref),
            firstMonth = firstMonth,
            currentMonth = ref.year == cur.year && ref.month == cur.month
        )
    }

    /** أول شهر في نطاق الاحتساب: تاريخ البدء إن وُجد، وإلا أقدم حركة/مرتب/صف إضافي. */
    private fun firstDataMonthIndex(
        manuals: List<CentralManual>,
        posts: List<SalaryPost>,
        extras: List<CentralOpRow>,
        start: Long
    ): Int? {
        if (start > 0L) {
            val r = monthOf(start)
            return r.year * 12 + r.month
        }
        var best: Long = 0L
        for (m in manuals) {
            if (isSalaryType(m.purpose)) continue
            val t = manualStamp(m)
            if (t > 0L && (best == 0L || t < best)) best = t
        }
        for (p in posts) {
            val t = parseDate(p.dateTime)
            if (t > 0L && (best == 0L || t < best)) best = t
        }
        for (e in extras) {
            val t = e.stamp
            if (t > 0L && (best == 0L || t < best)) best = t
        }
        if (best <= 0L) return null
        val r = monthOf(best)
        return r.year * 12 + r.month
    }
}
