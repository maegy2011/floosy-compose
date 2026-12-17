package com.amr.floosy.data.sms

import com.amr.floosy.domain.model.SmsRule

/**
 * مطابقة قوالب الرسايل — منطق خالص بلا أي اعتماديات أندرويد (قابل لاختبار JVM).
 * (نسخة Kotlin من RulePreview.java / CentralMatch.java / RuleNear.java)
 *
 * القالب أجزاء مفصولة بـ #، وكل جزء لازم يظهر في نص الرسالة بالترتيب.
 */
object SmsRuleMatcher {

    /** تحويل الأرقام العربية/الفارسية إلى أرقام لاتينية. */
    fun normalizeArabicDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')   // ٠-٩
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')   // ۰-۹
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    /** توحيد الحروف وإزالة التشكيل وترقيم آخر السطر قبل المقارنة. */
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

    /** أجزاء القاعدة مقسومة على # (كل جزء كلمة ثابتة لازم تظهر في الرسالة). */
    fun ruleKeys(ruleText: String?): List<String> {
        if (ruleText == null) return emptyList()
        val out = ArrayList<String>()
        for (part in tidy(ruleText).split("#")) {
            val q = part.trim()
            if (q.isNotEmpty()) out.add(q)
        }
        return out
    }

    /** الأجزاء لازم تظهر بالترتيب وممكن يكون بينها كلام. */
    fun ordered(body: String, parts: List<String>): Boolean {
        var from = 0
        for (p in parts) {
            val i = body.indexOf(p, from)
            if (i < 0) return false
            from = i + p.length
        }
        return true
    }

    /** هل الرسالة تطابق القاعدة؟ يُقارن بعد توحيد الحروف والأرقام. */
    fun matches(ruleText: String?, body: String?): Boolean {
        if (ruleText == null || body == null) return false
        val keys = ruleKeys(ruleText).map { normalizeArabicDigits(it) }
        if (keys.isEmpty()) return false
        val nb = normalizeArabicDigits(tidy(body))
        return ordered(nb, keys)
    }

    /** عدد الرسايل اللي تطابق القاعدة من قائمة نصوص. */
    fun previewCount(ruleText: String?, bodies: List<String>): Int {
        if (ruleText == null || bodies.isEmpty()) return 0
        var n = 0
        for (b in bodies) if (matches(ruleText, b)) n++
        return n
    }

    /**
     * درجة القرب: عدد أجزاء القالب اللي جت بالترتيب في نص الرسالة.
     * تستخدمها شاشة المراجعة لرصد الرسايل القريبة غير المطابقة.
     */
    fun nearScore(body: String?, parts: List<String>): Int {
        if (body == null || parts.isEmpty()) return 0
        val nb = normalizeArabicDigits(tidy(body))
        var from = 0
        var hit = 0
        for (q in parts) {
            val key = normalizeArabicDigits(q)
            val i = nb.indexOf(key, from)
            if (i < 0) break
            hit++
            from = i + key.length
        }
        return hit
    }

    /** درجة القرب لقاعدة نصها قالب كامل (نسخة RuleNear.score). */
    fun nearScore(body: String?, ruleText: String?): Int =
        nearScore(body, ruleKeys(ruleText))

    /** قريبة بمنطق المعاينة: جابت نص القالب أو أكتر (RuleNear.near). */
    fun near(score: Int, total: Int): Boolean = total > 0 && score * 2 >= total

    /** غير مطابقة لكنها قريبة (بمنطق عدّ المعاينة في RuleNear.countExact). */
    fun isNear(ruleText: String?, body: String?): Boolean {
        if (ruleText == null || body == null) return false
        val parts = ruleKeys(ruleText)
        if (parts.isEmpty()) return false
        if (matches(ruleText, body)) return false
        val sc = nearScore(body, parts)
        return near(sc, parts.size)
    }

    /**
     * قريبة بمنطق تسجيل المراجعة في SmsAlertReceiver:
     * القاعدة جزأين على الأقل، مش مطابقة، وناقص جزء واحد على الأكثر أو 95%+.
     */
    fun isNearMiss(ruleText: String?, body: String?): Boolean {
        if (ruleText == null || body == null) return false
        val parts = ruleKeys(ruleText)
        val n = parts.size
        if (n < 2) return false
        if (matches(ruleText, body)) return false
        val sc = nearScore(body, parts)
        if (sc <= 0) return false
        return n - sc <= 1 || sc * 100 >= n * 95
    }

    /** عدد الرسايل القريبة غير المطابقة من قائمة نصوص (للمعاينة). */
    fun previewNearCount(ruleText: String?, bodies: List<String>): Int {
        if (ruleText == null || bodies.isEmpty()) return 0
        var n = 0
        for (b in bodies) if (isNear(ruleText, b)) n++
        return n
    }

    /** عدد الرسايل القريبة بمنطق التسجيل (95% / ناقص جزء). */
    fun nearMissCount(ruleText: String?, bodies: List<String>): Int {
        if (ruleText == null || bodies.isEmpty()) return 0
        var n = 0
        for (b in bodies) if (isNearMiss(ruleText, b)) n++
        return n
    }

    /** أول قاعدة قريبة (غير مطابقة) من قائمة قواعد — أو null. */
    fun nearMiss(body: String?, rules: List<SmsRule>): SmsRule? {
        if (body == null || rules.isEmpty()) return null
        for (rule in rules) {
            if (matches(rule.text, body)) continue
            if (isNearMiss(rule.text, body)) return rule
        }
        return null
    }
}
