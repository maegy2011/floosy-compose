package com.amr.floosy.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject

/**
 * مكتبة ألوان الصفحات — نسخة Kotlin من PageColors.java القديمة.
 * الخريطة تُخزَّن كـ JSON في AppPreferences.pageColors:
 * {"ahli":"#0F4C75","home":"#0088CC",...}
 */
object PageColors {

    const val AHLI = "ahli"
    const val CENTRAL = "central"
    const val WE = "we"
    const val ETISALAT = "etisalat"
    const val VODAFONE = "vodafone"
    const val REQUEST = "request"
    const val HOME = "home"
    const val SETTINGS = "settings"

    /** ألوان افتراضية من باليت أزرق موحّد حتى تبقى الدرجات متناسقة. */
    private val DEFAULTS = mapOf(
        AHLI to "#1F2A33",
        CENTRAL to "#135272",
        WE to "#0088CC",
        ETISALAT to "#26A5E4",
        VODAFONE to "#4698C1",
        REQUEST to "#003652",
        HOME to "#0088CC",
        SETTINGS to "#135272"
    )

    /** ألوان جاهزة للاختيار السريع في شاشة ألوان الصفحات. */
    val PRESETS = listOf(
        "#135272", "#003652", "#0088CC", "#26A5E4", "#4698C1", "#1F2A33",
        "#2E7D32", "#00695C", "#6A1B9A", "#AD1457", "#C62828", "#EF6C00",
        "#455A64", "#4E342E"
    )

    fun pages(): List<String> = listOf(
        AHLI, CENTRAL, WE, ETISALAT, VODAFONE, REQUEST, HOME, SETTINGS
    )

    fun label(page: String): String = when (page) {
        CENTRAL -> "المركزي"
        WE -> "WE"
        ETISALAT -> "اتصالات"
        VODAFONE -> "فودافون"
        REQUEST -> "الريكوست"
        HOME -> "الرئيسية"
        SETTINGS -> "الإعدادات العامة"
        else -> "الأهلي"
    }

    fun defaultHex(page: String): String = DEFAULTS[page] ?: "#1F2A33"

    fun defaults(): Map<String, String> = DEFAULTS

    // ─── JSON ↔ خريطة ───

    fun parse(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        val out = HashMap<String, String>()
        try {
            val o = JSONObject(json)
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = o.optString(k, "")
                if (v.isNotEmpty()) out[k] = v
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return out
    }

    fun toJson(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return try {
            val o = JSONObject()
            for ((k, v) in map) if (v.isNotEmpty()) o.put(k, v)
            o.toString()
        } catch (_: Exception) {
            ""
        }
    }

    fun hex(json: String?, page: String): String = parse(json)[page] ?: defaultHex(page)

    fun isCustom(json: String?, page: String): Boolean = parse(json).containsKey(page)

    fun withColor(json: String?, page: String, hex: String): String {
        val map = HashMap(parse(json))
        map[page] = hex
        return toJson(map)
    }

    fun clearColor(json: String?, page: String): String {
        val map = HashMap(parse(json))
        map.remove(page)
        return toJson(map)
    }

    // ─── ألوان Compose ───

    /** تحويل "#RRGGBB" إلى Color، أو null لو الصيغة غير صالحة. */
    fun parseHex(hex: String?): Color? {
        if (hex == null) return null
        val h = hex.trim().removePrefix("#")
        if (h.length != 6) return null
        return try {
            Color(0xFF000000L or h.toLong(16))
        } catch (_: Exception) {
            null
        }
    }

    fun color(hex: String?): Color = parseHex(hex) ?: Color(0xFF1F2A33)

    fun colorOf(json: String?, page: String): Color = color(parse(json)[page] ?: defaultHex(page))

    fun toHex(color: Color): String {
        val rgb = color.toArgb().toLong() and 0xFFFFFFL
        return "#" + rgb.toString(16).uppercase().padStart(6, '0')
    }

    // ─── اشتقاق الدرجات (مطابق PageColors.java) ───

    /** أساس مزج الألوان: أبيض في الوضع النهاري وغامق في الليلي. */
    fun base(dark: Boolean): Long = if (dark) 0xFF101A24 else 0xFFFFFFFF

    fun mix(a: Long, b: Long, t: Float): Long {
        val ar = (a shr 16) and 0xFFL
        val ag = (a shr 8) and 0xFFL
        val ab = a and 0xFFL
        val br = (b shr 16) and 0xFFL
        val bg = (b shr 8) and 0xFFL
        val bb = b and 0xFFL
        val r = (ar + (br - ar) * t).toLong()
        val g = (ag + (bg - ag) * t).toLong()
        val bl = (ab + (bb - ab) * t).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or bl
    }

    /** الدرجة الفاتحة المشتقة لرؤوس الجداول والصف المتناوب وعناوين الكروت. */
    fun light(json: String?, page: String, dark: Boolean): Color {
        val hLong = colorOf(json, page).toArgb().toLong() and 0xFFFFFFL
        return Color(mix(hLong, base(dark), 0.90f))
    }

    /** خلفية الصفحة: مزج 60% من لون الهيدر مع الأساس. */
    fun pageBackground(json: String?, page: String, dark: Boolean): Color {
        val hLong = colorOf(json, page).toArgb().toLong() and 0xFFFFFFL
        return Color(mix(hLong, base(dark), 0.60f))
    }

    /** لون نص مقروء فوق لون معين. */
    fun onColor(bg: Color): Color {
        val luminance = 0.299 * bg.red + 0.587 * bg.green + 0.114 * bg.blue
        return if (luminance > 0.6) Color(0xFF101A24) else Color(0xFFFFFFFF)
    }
}
