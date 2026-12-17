package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.SchedItem
import java.util.Calendar

/**
 * محرك الريكوست — نسخة Kotlin نقية من RequestMatch / RequestMinStore / SchedStore /
 * RequestLoader القديمة. بلا أي اعتماديات أندرويد حتى يُختبر على JVM.
 */
object RequestEngine {

    const val FMT = "yyyy-MM-dd HH:mm"
    const val WINDOW_30: Long = 30L * 24 * 3600 * 1000
    const val SCHED_DONE_PREFIX = "sched_done:"

    val MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val UNIT_WORDS = arrayOf("EGP", "جم", "جنيه", "جنيها", "جنيهات", "LE")
    private val EDGE_PUNCT = Regex("^[\\p{Punct}،؛؟]+|[\\p{Punct}،؛؟]+$")

    /** بند مستحق من الإشعارات المجدولة (نظير SchedStore.Dued). */
    data class Due(
        val key: String,
        val text: String,
        val dateTime: String,
        val period: String,
        val stamp: Long
    )

    /** مرتب مسجل بصيغة (نص التاريخ، الطابع الزمني). */
    data class SalaryStamp(val dateTime: String, val stamp: Long)

    // ─── توحيد النص ───

    fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when {
                ch in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
                ch in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                ch == '\u066B' -> sb.append('.')
                ch == '\u066C' || ch == ',' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** إزالة التشكيل وتوحيد الحروف وترقيم آخر السطر قبل المقارنة. */
    fun tidy(text: String?): String {
        if (text == null) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val mark = (ch in '\u064B'..'\u0652') || ch == '\u0670' ||
                (ch in '\u06D6'..'\u06ED')
            if (mark) continue
            val normalized = when (ch) {
                'أ', 'إ', 'آ' -> 'ا'
                'ة' -> 'ه'
                'ى' -> 'ي'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                else -> ch
            }
            sb.append(normalized)
        }
        var t = sb.toString().replace(Regex("\\s+"), " ").trim()
        var end = t.length
        while (end > 0 && ".?!…،؛:".indexOf(t[end - 1]) >= 0) end--
        t = t.substring(0, end).trim()
        return t
    }

    /** توحيد الحروف والأرقام معًا. */
    fun norm(text: String?): String = normalizeDigits(tidy(text))

    // ─── مطابقة القوالب ───

    /** كلمات القالب بعد توحيد الحروف ورمي الأرقام والوحدات. */
    fun keys(template: String?): List<String> {
        val out = ArrayList<String>()
        if (template == null) return out
        val b = norm(template)
        for (raw in b.split(Regex("\\s+"))) {
            val w = raw.replace(EDGE_PUNCT, "")
            if (w.isEmpty()) continue
            if (w.any { it.isDigit() }) continue
            if (w in UNIT_WORDS) continue
            if (w in out) continue
            out.add(w)
        }
        return out
    }

    /** المطابقة تتطلب وجود كل كلمات القالب في الرسالة، بغض النظر عن الأرقام. */
    fun hit(template: String?, body: String?): Boolean {
        if (body == null) return false
        val ks = keys(template)
        if (ks.isEmpty()) return false
        val nb = norm(body)
        for (k in ks) if (!nb.contains(k)) return false
        return true
    }

    /** أول قالب يطابق نص الرسالة أو null. */
    fun firstMatch(templates: List<String>, body: String?): String? {
        if (body == null) return null
        for (t in templates) if (hit(t, body)) return t
        return null
    }

    // ─── عتبة الرصيد ───

    fun isSnoozed(snoozedUntil: Long, now: Long): Boolean = now < snoozedUntil

    fun shouldShow(
        threshold: Double,
        balance: Double,
        dismissed: Double,
        hasDismissed: Boolean,
        snoozedUntil: Long,
        now: Long
    ): Boolean {
        if (threshold <= 0.0) return false
        if (isSnoozed(snoozedUntil, now)) return false
        if (balance >= threshold) return false
        if (hasDismissed && balance >= dismissed) return false
        return true
    }

    // ─── الإشعارات المجدولة ───

    fun parse(dt: String?): Long = CentralEngine.parseDate(dt)

    fun fmt(stamp: Long): String = CentralEngine.fmt(stamp, FMT)

    private fun ymKey(stamp: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = stamp
        return cal.get(Calendar.YEAR).toString() + "-" + (cal.get(Calendar.MONTH) + 1)
    }

    private fun yearOf(stamp: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = stamp
        return cal.get(Calendar.YEAR)
    }

    private fun monthName(stamp: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = stamp
        val m = cal.get(Calendar.MONTH)
        return if (m in MONTHS.indices) MONTHS[m] else ""
    }

    /** بند مع يوم الراتب: بند مستقل لكل مرتب، مفتاحه الشهر والسنة. */
    fun salaryDues(
        item: SchedItem,
        salaries: List<SalaryStamp>,
        now: Long,
        dismissed: Set<String>
    ): List<Due> {
        val out = ArrayList<Due>()
        val sorted = salaries.filter { it.stamp > 0 }.sortedBy { it.stamp }
        val anySeen = dismissed.any { it.startsWith(item.id + "_") }
        for (s in sorted) {
            if (s.stamp > now) continue
            val ym = ymKey(s.stamp)
            val key = item.id + "_" + ym + "_" + s.dateTime
            if (key in dismissed) continue
            if (!item.repeat && anySeen) continue   // مرة واحدة فقط
            out.add(
                Due(
                    key = key,
                    text = item.text,
                    dateTime = s.dateTime,
                    period = "مرتب " + monthName(s.stamp) + " " + yearOf(s.stamp),
                    stamp = s.stamp
                )
            )
            if (!item.repeat) break
        }
        return out
    }

    /** بند بتاريخ يوم محدد: مرة واحدة أو شهري (كل شهر مفتاح مستقل). */
    fun fixedDues(
        item: SchedItem,
        now: Long,
        dismissed: Set<String>
    ): List<Due> {
        val out = ArrayList<Due>()
        val t = parse(item.dt)
        if (t <= 0L) return out
        if (item.repeat) {
            val nc = Calendar.getInstance()
            nc.timeInMillis = now
            val tc = Calendar.getInstance()
            tc.timeInMillis = t
            // الشهور اللي فاتت لازم تظهر كمتأخرة، مش الشهر الحالي بس
            val sy = tc.get(Calendar.YEAR)
            val sm = tc.get(Calendar.MONTH) + 1
            val ey = nc.get(Calendar.YEAR)
            val em = nc.get(Calendar.MONTH) + 1
            var y = sy
            var m = sm
            while (y < ey || (y == ey && m <= em)) {
                val cur = Calendar.getInstance()
                cur.clear()
                cur.set(
                    y, m - 1,
                    tc.get(Calendar.DAY_OF_MONTH),
                    tc.get(Calendar.HOUR_OF_DAY),
                    tc.get(Calendar.MINUTE), 0
                )
                val at = cur.timeInMillis
                val key = item.id + "_" + ymKey(at)
                if (at <= now && key !in dismissed) {
                    out.add(
                        Due(
                            key = key,
                            text = item.text,
                            dateTime = fmt(at),
                            period = "كل شهر " + tc.get(Calendar.DAY_OF_MONTH),
                            stamp = at
                        )
                    )
                }
                m++
                if (m > 12) {
                    m = 1
                    y++
                }
            }
        } else {
            val key = item.id + "_once"
            if (t <= now && key !in dismissed) {
                out.add(
                    Due(
                        key = key,
                        text = item.text,
                        dateTime = item.dt,
                        period = monthName(t) + " " + yearOf(t),
                        stamp = t
                    )
                )
            }
        }
        return out
    }

    /** كل البنود المستحقة الآن مرتبة بالأقدم أولًا. */
    fun due(
        items: List<SchedItem>,
        salaries: List<SalaryStamp>,
        now: Long,
        dismissed: Set<String>
    ): List<Due> {
        val out = ArrayList<Due>()
        for (it in items) {
            if (!it.enabled) continue
            if (it.text.isBlank()) continue
            if (it.mode == 0) out.addAll(salaryDues(it, salaries, now, dismissed))
            else out.addAll(fixedDues(it, now, dismissed))
        }
        out.sortBy { it.stamp }
        return out
    }
}
