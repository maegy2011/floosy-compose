package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.RequestMin

/**
 * محرك شارات الريكوست — نسخة Kotlin نقية من RequestBadge.refresh القديمة.
 *
 * الشارة = عدد الرسائل الجديدة منذ آخر مشاهدة + تنبيه الحد الأدنى (لو ظهر)
 * + بنود الإشعارات المجدولة المستحقة. بلا أي اعتماديات أندرويد حتى يُختبر على JVM.
 */
object BadgeEngine {

    /** عدد التنبيهات الأحدث من آخر مشاهدة (نظير it.stamp > seen). */
    fun newCount(alertStamps: List<Long>, seenStamp: Long): Int =
        alertStamps.count { it > seenStamp }

    /** التنبيه مؤجَّل لو وقت التأجيل في المستقبل. */
    fun isSnoozed(snoozedUntil: Long, now: Long): Boolean = now < snoozedUntil

    /** هل يظهر تنبيه الحد الأدنى؟ عتبة موجبة + غير مسحوب + غير مؤجَّل. */
    fun minShouldShow(
        threshold: Double,
        hasDismissed: Boolean,
        snoozedUntil: Long,
        now: Long
    ): Boolean {
        if (threshold <= 0.0) return false
        if (hasDismissed) return false
        if (isSnoozed(snoozedUntil, now)) return false
        return true
    }

    fun minShouldShow(min: RequestMin?, now: Long): Boolean {
        if (min == null) return false
        return minShouldShow(min.threshold, min.hasDismissed, min.snoozedUntil, now)
    }

    /** إجمالي الشارة من الأعداد الجاهزة (نظير RequestStore.setBadge). */
    fun total(newAlerts: Int, dueSchedCount: Int, minBalanceDue: Boolean): Int {
        val a = if (newAlerts > 0) newAlerts else 0
        val d = if (dueSchedCount > 0) dueSchedCount else 0
        return a + d + if (minBalanceDue) 1 else 0
    }

    /** الشارة من طوابع التنبيهات وآخر مشاهدة (نظير RequestBadge.refresh). */
    fun count(
        alertStamps: List<Long>,
        seenStamp: Long,
        dueSchedCount: Int,
        minBalanceDue: Boolean
    ): Int = total(newCount(alertStamps, seenStamp), dueSchedCount, minBalanceDue)
}
