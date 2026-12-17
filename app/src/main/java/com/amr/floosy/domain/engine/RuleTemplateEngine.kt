package com.amr.floosy.domain.engine

/**
 * محرك قوالب الرسائل — نسخة Kotlin نقية من منطق RuleNear/RulesCardAdd للتحويل
 * التلقائي لنص رسالة حقيقية إلى قالب بـ# (قابل للاختبار على JVM، بلا أندرويد).
 *
 * الفكرة: الأرقام والمبالغ والتواريخ في الرسالة بتتغير كل مرة، فبتتحول لعلامة #
 * والأجزاء الثابتة (الكلام) بتفضل زي ما هي. القالب أجزاء مفصولة بـ# وكل جزء
 * لازم يظهر في الرسالة بالترتيب (نفس منطق SmsRuleMatcher).
 */
object RuleTemplateEngine {

    /** علامة الجزء المتغير — نفس الفاصل المستخدم في RulePreview.parts. */
    const val PLACEHOLDER = "#"

    /** توكن رقمي: أرقام متصلة، وممكن تشمل كسور/فواصل/شرطات/نقطتين (مبلغ، تاريخ، وقت). */
    private val NUMBER_TOKEN =
        Regex("\\d+(?:[\\u066B\\u066C.,:/\\-]\\d+)*")

    private val SPACES = Regex("\\s+")

    private const val EDGE_PUNCT = " \t\n\r،,؛;:.-/…"

    /** تحويل الأرقام العربية/الفارسية إلى أرقام لاتينية. */
    fun normalizeDigits(text: String?): String {
        if (text == null) return ""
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

    /** توحيد الحروف وإزالة التشكيل وترقيم آخر السطر — نفس SmsRuleMatcher.tidy. */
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
        var t = sb.toString().replace(SPACES, " ").trim()
        var end = t.length
        while (end > 0 && ".?!…،؛:".indexOf(t[end - 1]) >= 0) end--
        return t.substring(0, end).trim()
    }

    /**
     * بناء قالب تلقائي من نص رسالة حقيقية:
     * الأرقام والمبالغ والتواريخ تتحول إلى # ثم تتجمع الأجزاء الثابتة.
     * مثال: "تم خصم 500 جنيه من حسابك" → "تم خصم # جنيه من حسابك"
     */
    fun template(body: String?): String {
        if (body == null) return ""
        val t = normalizeDigits(tidy(body))
        if (t.isEmpty()) return ""
        val hashed = t.replace(NUMBER_TOKEN, " $PLACEHOLDER ")
        val parts = ArrayList<String>()
        for (raw in hashed.split('#')) {
            val part = raw.trim().trim { it in EDGE_PUNCT }.trim()
            if (part.isNotEmpty()) parts.add(part)
        }
        if (parts.isEmpty()) return ""
        val joined = parts.joinToString(" $PLACEHOLDER ")
        // لو الرسالة بتنتهي برقم، نحتفظ بعلامة # في الآخر عشان القالب يوضح ذلك.
        return if (hashed.trim().endsWith(PLACEHOLDER)) "$joined $PLACEHOLDER" else joined
    }

    /** أجزاء القالب الثابتة (مقسومة على #) بعد التوحيد — نفس SmsRuleMatcher.ruleKeys. */
    fun keys(template: String?): List<String> {
        if (template == null) return emptyList()
        val out = ArrayList<String>()
        for (raw in tidy(template).split('#')) {
            val q = raw.trim()
            if (q.isNotEmpty()) out.add(q)
        }
        return out
    }

    /** هل النص المستخدم قالب فيه # فعلاً؟ */
    fun isTemplate(text: String?): Boolean =
        text != null && text.contains(PLACEHOLDER)

    /**
     * تحويل تلقائي عند الحفظ (نظير autoHash في RulesCardStore):
     * لو النص أصلاً فيه # يفضل زي ما هو، وإلا يتحول لقالب من الرسالة.
     * النتيجة الفاضية ترجع النص الأصلي trimmed حتى لا تُفقد قاعدة.
     */
    fun autoTemplate(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return ""
        if (isTemplate(clean)) return clean
        val tpl = template(clean)
        return tpl.ifEmpty { clean }
    }

    /** قالب القاعدة من نص رسالة قريبة (نظير التحويل التلقائي عند القبول). */
    fun templateForRule(body: String): String = autoTemplate(body)
}
