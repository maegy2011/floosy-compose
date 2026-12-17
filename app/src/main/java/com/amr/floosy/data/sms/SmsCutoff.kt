package com.amr.floosy.data.sms

/**
 * حد قراءة الرسائل الموحد: يبدأ من تاريخ الفوترة أو الرصيد الافتتاحي،
 * وإلا 180 يوماً مع إشعار. (نسخة Kotlin من SmsCutoff.java)
 */
object SmsCutoff {

    /** شبكة الأمان: 180 يوماً عند غياب تاريخ الفوترة. */
    const val WINDOW_180: Long = 180L * 24L * 60L * 60L * 1000L

    /** الحد الافتراضي: الآن ناقص 180 يوماً. */
    fun ago(now: Long = System.currentTimeMillis()): Long = now - WINDOW_180

    /**
     * حد البطاقة: تاريخ بداية الفوترة (periodStart)، ثم تاريخ الرصيد
     * الافتتاحي (openingStart)، ثم شبكة الأمان 180 يوماً.
     */
    fun card(
        periodStart: Long,
        openingStart: Long,
        now: Long = System.currentTimeMillis()
    ): Long {
        if (periodStart > 0L) return periodStart
        if (openingStart > 0L) return openingStart
        return ago(now)
    }

    /** إشعار موحد يُعرض أعلى الجدول عند غياب تاريخ الفوترة. */
    fun notice(): String =
        "تاريخ الفوترة مش متظبط — معروض آخر 180 يوم — اظبط الفوترة من الإعدادات"
}
