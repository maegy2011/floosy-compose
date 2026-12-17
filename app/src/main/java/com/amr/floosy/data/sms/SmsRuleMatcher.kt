package com.amr.floosy.data.sms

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
}
