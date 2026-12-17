package com.amr.floosy.data.backup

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
