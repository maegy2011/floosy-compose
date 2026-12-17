package com.amr.floosy.data.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.amr.floosy.domain.engine.BadgeEngine
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.domain.engine.SchedNotifyEngine
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * عامل خلفي دوري للإشعارات المجدولة (نظير SchedStore.notify / RequestNotify القديمة):
 * يحسب البنود المستحقة، ينشر إشعارًا لكل بند، يسجّل "sched_done:<key>" في sms_ignores
 * حتى لا يتكرر، ثم ينشر إشعار "الريكوست" اليومي (مرة واحدة كحد أقصى).
 * الجسم كله محمي ضد الانهيار.
 */
class SchedWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SchedEntryPoint {
        fun schedItemRepository(): SchedItemRepository
        fun smsIgnoreRepository(): SmsIgnoreRepository
        fun requestMinRepository(): RequestMinRepository
        fun salaryPostRepository(): SalaryPostRepository
    }

    override suspend fun doWork(): Result {
        return try {
            val entry = EntryPointAccessors.fromApplication(
                applicationContext,
                SchedEntryPoint::class.java
            )
            val items = entry.schedItemRepository().getAll().first()
            val ignores = entry.smsIgnoreRepository().getAll().first()
            val salaries = entry.salaryPostRepository().getAll().first()
            val doneKeys = ignores.map { it.key }.toSet()
            val salStamps = salaries.map {
                RequestEngine.SalaryStamp(it.dateTime, RequestEngine.parse(it.dateTime))
            }
            val now = System.currentTimeMillis()
            val dues = SchedNotifyEngine.due(items, salStamps, now, doneKeys)
            val seen = doneKeys.toMutableSet()

            // إشعار لكل بند مستحق + تسجيل التنفيذ فقط بعد نجاح النشر لمنع التكرار
            for (due in dues) {
                val fullKey = SchedNotifyEngine.dismissKey(due.key)
                if (fullKey in seen) continue
                val text = if (due.period.isBlank()) due.text else "${due.text} — ${due.period}"
                val posted = FloosyNotifications.notifySched(
                    applicationContext,
                    "تنبيه مجدول",
                    text,
                    due.key
                )
                if (!posted) continue
                try {
                    entry.smsIgnoreRepository().insert(SmsIgnore(key = fullKey, stamp = now))
                    seen.add(fullKey)
                } catch (_: Exception) {
                }
            }

            // إشعار الريكوست اليومي (مرة واحدة في اليوم كحد أقصى)
            postDailyRequestNotification(entry, dues.size, now)

            Result.success()
        } catch (_: Throwable) {
            // الفشل لا يُسقط العامل ولا يعيد الجدولة القسرية
            Result.success()
        }
    }

    private suspend fun postDailyRequestNotification(
        entry: SchedEntryPoint,
        dueSchedCount: Int,
        now: Long
    ) {
        try {
            val prefs = applicationContext.getSharedPreferences(PREFS_SEEN, Context.MODE_PRIVATE)
            val lastNotify = prefs.getLong(KEY_LAST_NOTIFY, 0L)
            if (!SchedNotifyEngine.shouldNotifyToday(lastNotify, now)) return
            val min = entry.requestMinRepository().getOnce()
            val minDue = BadgeEngine.minShouldShow(min, now)
            val count = SchedNotifyEngine.requestCount(dueSchedCount, minDue)
            if (count <= 0) return
            // لا نعلّم اليوم كمنفذ إلا لو الإشعار اتنشر فعلًا (إذن الإشعارات مرفوض = إعادة المحاولة)
            if (!FloosyNotifications.notifyRequest(applicationContext, count)) return
            prefs.edit().putLong(KEY_LAST_NOTIFY, System.currentTimeMillis()).apply()
        } catch (_: Exception) {
        }
    }

    companion object {
        const val UNIQUE_NAME = "floosy_sched_worker"
        private const val PREFS_SEEN = "sched_seen"
        private const val KEY_LAST_NOTIFY = "lastNotify"

        /** جدولة دورية كل 15 دقيقة (أقل مدة يسمح بها WorkManager). */
        fun enqueue(context: Context) {
            try {
                val request = PeriodicWorkRequestBuilder<SchedWorker>(
                    15, TimeUnit.MINUTES
                ).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (_: Exception) {
            }
        }
    }
}
