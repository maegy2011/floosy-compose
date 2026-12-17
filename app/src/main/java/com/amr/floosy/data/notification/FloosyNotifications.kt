package com.amr.floosy.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.amr.floosy.MainActivity
import com.amr.floosy.data.sms.SmsPerm

/** إشعارات التطبيق: إنشاء القنوات وإرسال التنبيهات بحماية كاملة من الانهيار. */
object FloosyNotifications {

    const val CHANNEL_SMS = "floosy_sms"
    const val CHANNEL_BALANCE = "floosy_balance"
    const val CHANNEL_SCHED = "floosy_sched"
    const val CHANNEL_REQUEST = "request_new"

    private const val REQUEST_NOTIFY_ID = 9001

    /** إنشاء قنوات الإشعارات مرة واحدة (API 26+). */
    fun ensureChannels(context: Context) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val sms = NotificationChannel(
                CHANNEL_SMS,
                "تنبيهات الرسائل",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val balance = NotificationChannel(
                CHANNEL_BALANCE,
                "تنبيهات الأرصدة",
                NotificationManager.IMPORTANCE_HIGH
            )
            val sched = NotificationChannel(
                CHANNEL_SCHED,
                "التنبيهات المجدولة",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val request = NotificationChannel(
                CHANNEL_REQUEST,
                "الريكوست",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { setShowBadge(true) }
            manager.createNotificationChannel(sms)
            manager.createNotificationChannel(balance)
            manager.createNotificationChannel(sched)
            manager.createNotificationChannel(request)
        } catch (_: Exception) {
        }
    }

    /** إشعار تنبيه رصيد. لا يفعل شيئًا (يرجع false) لو إذن الإشعارات مرفوض. */
    fun notifyBalanceAlert(
        context: Context,
        title: String,
        text: String,
        key: String = ""
    ): Boolean = post(
        context, CHANNEL_BALANCE, title, text,
        idOverride = if (key.isBlank()) null else stableId("bal:" + key)
    )

    /** إشعار قاعدة رسالة (خصم/إضافة). */
    fun notifySmsRule(
        context: Context,
        title: String,
        text: String,
        key: String = ""
    ): Boolean = post(
        context, CHANNEL_SMS, title, text,
        idOverride = if (key.isBlank()) null else stableId("sms:" + key)
    )

    /** إشعار بند مجدول مستحق — معرّفه مشتق من مفتاح البند حتى ينفرد كل بند بإشعاره. */
    fun notifySched(context: Context, title: String, text: String, key: String): Boolean =
        post(
            context, CHANNEL_SCHED, title, text,
            idOverride = stableId("sched:" + key), number = 1
        )

    /** إشعار الريكوست (نظير RequestNotify.refresh): شارة + نص بعدد الرسائل الجديدة. */
    fun notifyRequest(context: Context, count: Int): Boolean {
        try {
            ensureChannels(context)
            val manager = NotificationManagerCompat.from(context)
            if (count <= 0) {
                manager.cancel(REQUEST_NOTIFY_ID)
                LauncherBadge.apply(context, 0)
                return false
            }
            if (!SmsPerm.hasNotificationPermission(context)) return false
            val builder = NotificationCompat.Builder(context, CHANNEL_REQUEST)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("الريكوست")
                .setContentText("عندك $count رسايل جديدة")
                .setNumber(count)
                .setContentIntent(contentIntent(context))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            manager.notify(REQUEST_NOTIFY_ID, builder.build())
            LauncherBadge.apply(context, count)
            return true
        } catch (_: SecurityException) {
            return false
        } catch (_: Exception) {
            return false
        }
    }

    private fun post(
        context: Context,
        channelId: String,
        title: String,
        text: String,
        idOverride: Int? = null,
        number: Int? = null
    ): Boolean {
        try {
            if (!SmsPerm.hasNotificationPermission(context)) return false
            ensureChannels(context)
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent(context))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            if (number != null) builder.setNumber(number)
            val id = idOverride
                ?: stableId(channelId + "|" + title + "|" + text)
            NotificationManagerCompat.from(context).notify(id, builder.build())
            return true
        } catch (_: SecurityException) {
            return false
        } catch (_: Exception) {
            return false
        }
    }

    /** فتح التطبيق عند الضغط على الإشعار (بديل RequestNotify's RequestActivity). */
    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stableId(key: String): Int {
        val h = key.hashCode() and 0x7FFFFFFF
        return if (h == 0) 1 else h
    }
}
