package com.amr.floosy.domain.engine

import java.util.Locale

/**
 * حالة سطر العملية (ت مدفوع مقدما) — نسخة Kotlin نقية من OpModeStore/OpMonthStore القديمة.
 * لكل بنك/كارت لوحده وكل سطر لوحده بمفتاح عملية مبني من (التاريخ | المبلغ | النوع).
 * بدون أي اعتماديات أندرويد حتى يسهل اختبارها على JVM.
 *
 * الأوضاع: 0 = عرض واحتساب — 1 = عرض بدون احتساب — 2 = إخفاء بدون احتساب.
 */
object OpLineEngine {

    const val MODE_NORMAL = 0
    const val MODE_VIEW_ONLY = 1
    const val MODE_HIDDEN = 2

    /** الأوضاع بترتيب القائمة مع التسميات العربية (نفس نصوص OpTableUi.showMsgEx). */
    val MODE_OPTIONS: List<Pair<Int, String>> = listOf(
        MODE_NORMAL to "عرض واحتساب",
        MODE_VIEW_ONLY to "عرض بدون احتساب",
        MODE_HIDDEN to "إخفاء"
    )

    /**
     * مفتاح العملية — نفس صيغة OpModeStore.key القديمة:
     * dateTime + "|" + %.2f بالمكان العشري الإنجليزي + "|" + type.
     */
    fun opKey(dateTime: String?, amount: Double, type: String?): String =
        (dateTime ?: "") + "|" +
            String.format(Locale.US, "%.2f", amount) + "|" +
            (type ?: "")

    /** معرّف مركب مستخدم في جدولي op_modes و op_month: bank/cardId + "|" + opKey. */
    fun compositeId(owner: String, opKey: String): String = owner + "|" + opKey

    /** معرّف صف وضع العملية (bank = معرّف الكارت في شاشات الكروت). */
    fun modeId(bank: String, opKey: String): String = compositeId(bank, opKey)

    /** معرّف صف تجاوز الشهر. */
    fun monthId(cardId: String, opKey: String): String = compositeId(cardId, opKey)

    fun isHidden(mode: Int): Boolean = mode == MODE_HIDDEN

    /** هل يدخل السطر في المجاميع؟ الوضع 0 فقط. */
    fun isCounted(mode: Int): Boolean = mode == MODE_NORMAL

    fun isViewOnly(mode: Int): Boolean = mode == MODE_VIEW_ONLY

    fun isVisible(mode: Int): Boolean = mode != MODE_HIDDEN

    /** تسمية الوضع للعرض؛ أي وضع غير معروف يرجع تسمية الوضع العادي. */
    fun modeLabel(mode: Int): String =
        MODE_OPTIONS.firstOrNull { it.first == mode }?.second ?: MODE_OPTIONS[0].second

    /** مفتاح الشهر yyyy-MM من التاريخ النصي — نفس monthKey القديمة (أول 7 حروف). */
    fun monthOf(dateTime: String?): String {
        if (dateTime == null || dateTime.length < 7) return ""
        return dateTime.substring(0, 7)
    }

    /** الشهر الفعلي للسطر: التجاوز المحفوظ إن وُجد، وإلا شهر تاريخ العملية. */
    fun effectiveMonth(dateTime: String?, override: String?): String {
        if (!override.isNullOrBlank()) return override
        return monthOf(dateTime)
    }

    /**
     * إزاحة مفتاح شهر yyyy-MM بعدد شهور (سالب أو موجب) مع ضبط السنة عند الحدود —
     * نفس OpMonthStore.shift القديمة، وترجع نص الشهر كما هو لو غير صالح.
     */
    fun shiftMonth(month: String?, delta: Int): String {
        if (month == null) return ""
        return try {
            var y = month.substring(0, 4).toInt()
            var m = month.substring(5, 7).toInt() + delta
            while (m < 1) {
                m += 12
                y--
            }
            while (m > 12) {
                m -= 12
                y++
            }
            String.format(Locale.US, "%04d-%02d", y, m)
        } catch (_: Exception) {
            month
        }
    }
}
