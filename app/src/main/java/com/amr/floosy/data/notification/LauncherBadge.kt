package com.amr.floosy.data.notification

import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * شارة أيقونة التطبيق (نظير RequestBadge القديم بدون مكتبة خارجية):
 * محاولات بroadcast للتشغيلات المعروفة (سامسونج/سوني/إل جي/إتش تي سي) داخل runCatching،
 * وإن لم تدعمها الواجهة يبقى الرقم على الإشعار نفسه (setNumber).
 */
object LauncherBadge {

    fun apply(context: Context, count: Int) {
        try {
            val safe = count.coerceAtLeast(0)
            val pkg = context.packageName
            val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
            val cls = launch.component?.className ?: return
            val mfr = (Build.MANUFACTURER ?: "").lowercase()

            when {
                mfr.contains("samsung") || mfr.contains("samsng") -> {
                    send(
                        context,
                        Intent("android.intent.action.BADGE_COUNT_UPDATE").apply {
                            putExtra("badge_count", safe)
                            putExtra("badge_count_package_name", pkg)
                            putExtra("badge_count_class_name", cls)
                        }
                    )
                }
                mfr.contains("sony") || mfr.contains("ericsson") -> {
                    send(
                        context,
                        Intent("com.sonyericsson.home.action.UPDATE_BADGE").apply {
                            putExtra("com.sonyericsson.home.intent.extra.badge.PACKAGE_NAME", pkg)
                            putExtra("com.sonyericsson.home.intent.extra.badge.ACTIVITY_NAME", cls)
                            putExtra("com.sonyericsson.home.intent.extra.badge.SHOW_MESSAGE", safe > 0)
                            putExtra("com.sonyericsson.home.intent.extra.badge.MESSAGE", safe.toString())
                        }
                    )
                }
                mfr.contains("htc") -> {
                    send(
                        context,
                        Intent("com.htc.launcher.action.UPDATE_SHORTCUT").apply {
                            putExtra("packagename", pkg)
                            putExtra("count", safe)
                        }
                    )
                }
                mfr.contains("lge") || mfr.contains("lg") -> {
                    send(
                        context,
                        Intent("com.lge.launcher2.action.BADGE_COUNT_UPDATE").apply {
                            putExtra("badge_count", safe)
                            putExtra("badge_count_package_name", pkg)
                            putExtra("badge_count_class_name", cls)
                        }
                    )
                }
                mfr.contains("huawei") || mfr.contains("honor") -> {
                    send(
                        context,
                        Intent("com.huawei.android.launcher.action.CHANGE_BADGE").apply {
                            putExtra("package_name", pkg)
                            putExtra("class_name", cls)
                            putExtra("badge_count", safe)
                        }
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun send(context: Context, intent: Intent) {
        runCatching { context.sendBroadcast(intent) }
    }
}
