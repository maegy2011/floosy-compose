package com.amr.floosy.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * عجلة اختيار اللون — استعادة ColorWheelView القديمة:
 * الزاوية تحدّد الـ hue والبُعد عن المركز يحدّد الـ sat، مع هالة بيضاء في
 * المركز ومؤشر دائري مضيء على اللون المختار. تُعيد اللون بصيغة #RRGGBB.
 */
@Composable
fun ColorWheel(
    colorHex: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var hue by remember { mutableFloatStateOf(0f) }
    var sat by remember { mutableFloatStateOf(1f) }
    val currentOnPick by rememberUpdatedState(onPick)

    // مزامنة العجلة مع اللون المحفوظ/المكتوب خارجيًا
    LaunchedEffect(colorHex) {
        val argb = parseArgb(colorHex) ?: return@LaunchedEffect
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hue = hsv[0]
        sat = hsv[1].coerceIn(0.05f, 1f)
    }

    val inset = 8.dp
    val dotR = 18.dp
    val ringWidth = 6.dp

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = "عجلة اختيار اللون" }
            .pointerInput(Unit) {
                fun pickAt(p: Offset) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = min(cx, cy) - inset.toPx()
                    if (r <= 0f) return
                    val dx = p.x - cx
                    val dy = p.y - cy
                    var ang = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                    if (ang < 0f) ang += 360f
                    val dist = sqrt(dx * dx + dy * dy)
                    hue = ang
                    sat = (dist / r).coerceIn(0.05f, 1f)
                    val argb = android.graphics.Color.HSVToColor(
                        floatArrayOf(hue, sat, 1f)
                    )
                    currentOnPick(toHex(argb))
                }
                detectTapGestures { pos -> pickAt(pos) }
            }
            .pointerInput(Unit) {
                fun pickAt(p: Offset) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = min(cx, cy) - inset.toPx()
                    if (r <= 0f) return
                    val dx = p.x - cx
                    val dy = p.y - cy
                    var ang = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                    if (ang < 0f) ang += 360f
                    val dist = sqrt(dx * dx + dy * dy)
                    hue = ang
                    sat = (dist / r).coerceIn(0.05f, 1f)
                    val argb = android.graphics.Color.HSVToColor(
                        floatArrayOf(hue, sat, 1f)
                    )
                    currentOnPick(toHex(argb))
                }
                detectDragGestures { change, _ -> pickAt(change.position) }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = min(cx, cy) - inset.toPx()
        if (r <= 0f) return@Canvas
        // طيف الألوان الكامل حول المحيط
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                    Color.Blue, Color.Magenta, Color.Red
                ),
                center = Offset(cx, cy)
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        // مركز أبيض (تشبع صفر)
        drawCircle(color = Color.White, radius = r * 0.22f, center = Offset(cx, cy))
        // مؤشر الاختيار
        val rad = Math.toRadians(hue.toDouble())
        val px = cx + cos(rad).toFloat() * sat * r
        val py = cy + sin(rad).toFloat() * sat * r
        val dot = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 1f)))
        drawCircle(color = dot, radius = dotR.toPx(), center = Offset(px, py))
        drawCircle(
            color = Color.White,
            radius = dotR.toPx(),
            center = Offset(px, py),
            style = Stroke(width = ringWidth.toPx())
        )
    }
}

private fun parseArgb(hex: String): Int? {
    val h = hex.trim().removePrefix("#")
    if (h.length != 6) return null
    return try {
        (0xFF000000L or h.toLong(16)).toInt()
    } catch (_: Exception) {
        null
    }
}

private fun toHex(argb: Int): String =
    "#" + String.format(Locale.US, "%06X", argb and 0xFFFFFF)
