package com.amr.floosy.data.backup

/**
 * نطاق النسخة الاحتياطية — يحدد أي مجموعة بيانات تُصدَّر أو تُسترجَع.
 * كل نطاق يربط بمجموعة جداول من الجداول الـ19، مع الإعدادات/الصور/الرسايل
 * حيث تكون ذات صلة (نفس تقسيم BackupScope الفرعي في النسخة القديمة).
 */
enum class BackupScope(val label: String) {
    ALL("الكل"),
    BANK("كروت البنك"),
    VISA("كروت الفيزا"),
    INSTALLMENTS("الأقساط"),
    SALARY("المرتبات"),
    CENTRAL("البنك المركزي"),
    REQUESTS("الريكوستات"),
    SMS("قواعد الرسائل"),
    HOME("الرئيسية"),
    SETTINGS("الإعدادات");

    /** هل يضم النطاق الجدول صاحب هذا المفتاح في JSON؟ */
    fun includesTable(key: String): Boolean = this == ALL || key in tables

    /** هل يضم النطاق الإعدادات (darkTheme/pageColors)؟ */
    val includesPreferences: Boolean get() = this == ALL || this == SETTINGS

    /** هل يضم النطاق الصور (ملفات filesDir)؟ */
    val includesImages: Boolean get() = this == ALL || this == BANK || this == VISA

    /** هل يضم النطاق نسخة الرسايل (للعرض فقط)؟ */
    val includesSms: Boolean get() = this == ALL || this == SMS

    private val tables: Set<String>
        get() = when (this) {
            ALL -> ALL_TABLES
            BANK -> setOf("bankCards", "bankMovements", "transferFees", "adminFees", "balanceAlerts")
            VISA -> setOf("visaCards")
            INSTALLMENTS -> setOf("installmentPlans")
            SALARY -> setOf("salaryPosts")
            CENTRAL -> setOf("centralCards", "centralRules", "centralManuals")
            REQUESTS -> setOf("requestTemplates", "requestMin", "schedItems")
            SMS -> setOf("smsRules", "nearMiss", "smsIgnores")
            HOME -> setOf("homeTiles", "openings")
            SETTINGS -> emptySet()
        }

    companion object {
        /** مفاتيح الجداول الـ19 كاملة — نفس ترتيب تصدير BackupManager. */
        val ALL_TABLES: Set<String> = linkedSetOf(
            "bankCards", "bankMovements", "visaCards", "installmentPlans",
            "salaryPosts", "schedItems", "requestTemplates", "requestMin",
            "transferFees", "adminFees", "centralCards", "centralRules",
            "centralManuals", "smsRules", "nearMiss", "balanceAlerts",
            "homeTiles", "openings", "smsIgnores"
        )
    }
}

/**
 * ملخص محتوى النسخة الاحتياطية — يُستخدم للعرض بعد التصدير/الاستيراد
 * ولقراءة ملف نسخة قبل استرجاعه.
 */
data class BackupSummary(
    val timestamp: Long = 0L,
    val bankCards: Int = 0,
    val bankMovements: Int = 0,
    val visaCards: Int = 0,
    val installmentPlans: Int = 0,
    val salaryPosts: Int = 0,
    val schedItems: Int = 0,
    val requestTemplates: Int = 0,
    val requestMin: Int = 0,
    val transferFees: Int = 0,
    val adminFees: Int = 0,
    val centralCards: Int = 0,
    val centralRules: Int = 0,
    val centralManuals: Int = 0,
    val smsRules: Int = 0,
    val nearMiss: Int = 0,
    val balanceAlerts: Int = 0,
    val homeTiles: Int = 0,
    val openings: Int = 0,
    val smsIgnores: Int = 0,
    val preferences: Int = 0,
    val skipped: Int = 0,
    val imageCount: Int = 0,
    val smsCount: Int = 0
) {
    val total: Int
        get() = bankCards + bankMovements + visaCards + installmentPlans +
            salaryPosts + schedItems + requestTemplates + requestMin +
            transferFees + adminFees + centralCards + centralRules +
            centralManuals + smsRules + nearMiss + balanceAlerts +
            homeTiles + openings + smsIgnores + preferences

    /** وصف عربي مختصر يصلح لعرضه في Snackbar أو بطاقة. */
    fun describe(): String {
        val parts = ArrayList<String>()
        if (bankCards > 0) parts.add("كروت بنك: $bankCards")
        if (bankMovements > 0) parts.add("حركات: $bankMovements")
        if (visaCards > 0) parts.add("كروت فيزا: $visaCards")
        if (installmentPlans > 0) parts.add("أقساط: $installmentPlans")
        if (salaryPosts > 0) parts.add("مرتبات: $salaryPosts")
        if (schedItems > 0) parts.add("تذكيرات: $schedItems")
        if (requestTemplates > 0) parts.add("قوالب ريكوست: $requestTemplates")
        if (requestMin > 0) parts.add("حد الريكوست: $requestMin")
        if (transferFees > 0) parts.add("رسوم تحويل: $transferFees")
        if (adminFees > 0) parts.add("رسوم إدارية: $adminFees")
        if (centralCards > 0) parts.add("كروت سنترال: $centralCards")
        if (centralRules > 0) parts.add("قواعد سنترال: $centralRules")
        if (centralManuals > 0) parts.add("قيود سنترال: $centralManuals")
        if (smsRules > 0) parts.add("قواعد رسائل: $smsRules")
        if (nearMiss > 0) parts.add("رسائل قريبة: $nearMiss")
        if (balanceAlerts > 0) parts.add("تنبيهات رصيد: $balanceAlerts")
        if (homeTiles > 0) parts.add("بلاطات الرئيسية: $homeTiles")
        if (openings > 0) parts.add("افتتاحيات: $openings")
        if (smsIgnores > 0) parts.add("تجاهل رسائل: $smsIgnores")
        if (preferences > 0) parts.add("إعدادات: $preferences")
        if (imageCount > 0) parts.add("صور: $imageCount")
        if (smsCount > 0) parts.add("رسايل: $smsCount")

        val body = if (parts.isEmpty()) "لا توجد بيانات" else parts.joinToString(" — ")
        return if (skipped > 0) "$body — تم تخطي: $skipped" else body
    }
}
