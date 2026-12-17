package com.amr.floosy.data.migration

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/**
 * مسح لمرة واحدة لقواعد الرسايل القديمة (مركزي + كروت) لبداية نظيفة.
 * (نسخة Kotlin من IslandsWipe.java)
 */
object LegacyCleanup {
    private const val PREFS_NAME = "floosy_ui"
    private const val KEY_DONE = "islands_wipe_done"

    fun runOnce(context: Context) {
        try {
            val prefs: SharedPreferences =
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_DONE, false)) return

            var ok = true
            val dir = File(context.filesDir.parentFile, "shared_prefs")
            val files = dir.listFiles()
            if (files == null) {
                ok = false
            } else {
                for (file in files) {
                    val name = file.name
                    val hit = (name.startsWith("rl_") || name.startsWith("cnrl_")) &&
                        name.endsWith(".xml")
                    if (!hit) continue
                    if (!context.deleteSharedPreferences(name.removeSuffix(".xml"))) {
                        ok = false
                    }
                }
            }
            // المسح الفاشل ما يُعلّمهوش تم — يتجرب تاني في التشغيل الجاي
            if (!ok) return
            prefs.edit().putBoolean(KEY_DONE, true).apply()
        } catch (_: Exception) {
            // never throw; retry next launch
        }
    }
}
