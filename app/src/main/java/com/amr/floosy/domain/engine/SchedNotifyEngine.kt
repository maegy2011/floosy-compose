package com.amr.floosy.domain.engine

import com.amr.floosy.domain.model.SchedItem
import java.util.Calendar

/**
 * محرك الإشعارات المجدولة الخلفية — غلاف نقي حول [RequestEngine.due]
 * (نظير SchedStore.due + SchedStore.notifyToday + RequestNotify.refresh القديمة).
 * بلا أي اعتماديات أندرويد حتى يُختبر على JVM.
 */
object SchedNotifyEngine {

    /** مفتاح "تم التنفيذ" كما يُخزَّن في sms_ignores (sched_done:<key>). */
    fun dismissKey(key: String): String = RequestEngine.SCHED_DONE_PREFIX + key

    /** تنزع البادئة عن مفاتيح التنفيذ؛ يقبل المفاتيح المختومة أو العارية. */
    fun bareKeys(doneKeys: Collection<String>): Set<String> {
        val out = HashSet<String>(doneKeys.size)
        for (k in doneKeys) {
            out.add(
                if (k.startsWith(RequestEngine.SCHED_DONE_PREFIX))
                    k.removePrefix(RequestEngine.SCHED_DONE_PREFIX) else k
            )
        }
        return out
    }

    /** كل البنود المستحقة الآن مرتبة بالأقدم أولًا (مع مفاتيحها الأصلية). */
    fun due(
        items: List<SchedItem>,
        salaries: List<RequestEngine.SalaryStamp>,
        now: Long,
        doneKeys: Set<String>
    ): List<RequestEngine.Due> = RequestEngine.due(items, salaries, now, bareKeys(doneKeys))

    /**
     * البنود المستحقة فقط (بلا تكرار لكل بند).
     * بنود المرتب (mode == 0) تحتاج مرتبات مسجلة، فتُمرَّر عبر overload الثاني.
     */
    fun dueKeys(items: List<SchedItem>, nowMillis: Long, doneKeys: Set<String>): List<SchedItem> =
        dueKeys(items, emptyList(), nowMillis, doneKeys)

    fun dueKeys(
        items: List<SchedItem>,
        salaries: List<RequestEngine.SalaryStamp>,
        nowMillis: Long,
        doneKeys: Set<String>
    ): List<SchedItem> {
        val dues = due(items, salaries, nowMillis, doneKeys)
        val matched = ArrayList<SchedItem>()
        for (d in dues) {
            // صاحب البند هو أطول معرّف يطابق بادئة المفتاح (item.id + "_")
            var owner: SchedItem? = null
            for (it in items) {
                if (!d.key.startsWith(it.id + "_")) continue
                val current = owner
                if (current == null || it.id.length > current.id.length) owner = it
            }
            val chosen = owner ?: continue
            if (matched.none { it.id == chosen.id }) matched.add(chosen)
        }
        return matched
    }

    /** هل يُسمح بإشعار الريكوست اليوم؟ (بحد أقصى مرة واحدة في اليوم — نظير notifyToday) */
    fun shouldNotifyToday(lastNotify: Long, now: Long): Boolean {
        if (lastNotify <= 0L) return true
        val a = Calendar.getInstance().apply { timeInMillis = lastNotify }
        val b = Calendar.getInstance().apply { timeInMillis = now }
        val sameDay = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        return !sameDay
    }

    /** عدد الريكوست للإشعار = البنود المجدولة المستحقة + تنبيه الحد الأدنى (إن وُجد). */
    fun requestCount(dueSchedCount: Int, minBalanceDue: Boolean): Int =
        (if (dueSchedCount > 0) dueSchedCount else 0) + if (minBalanceDue) 1 else 0
}
