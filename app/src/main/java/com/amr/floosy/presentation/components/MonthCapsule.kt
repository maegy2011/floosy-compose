package com.amr.floosy.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val ARABIC_MONTHS = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

/** تحويل مفتاح yyyy-MM إلى تسمية مقروءة مثل "نوفمبر 2026" (زي CardMonthCapsule.label). */
fun monthCapsuleLabel(monthKey: String): String {
    return try {
        val year = monthKey.substring(0, 4).toInt()
        val month = monthKey.substring(5, 7).toInt()
        val name = ARABIC_MONTHS[(month - 1).coerceIn(0, 11)]
        "$name $year"
    } catch (_: Exception) {
        monthKey
    }
}

/**
 * كبسولة اختيار الشهر — استعادة CardMonthCapsule القديمة:
 * السهم الأيمن للسابق والأيسر للتالي، والشهر في المنتصف.
 * في RTL أول عنصر في الصف يظهر على اليمين، لذا زر السابق أولًا.
 *
 * @param monthKey مفتاح الشهر بصيغة yyyy-MM (نص غير صالح يُعرض كما هو).
 * @param canNext تعطيل زر الشهر التالي عند آخر شهر متاح.
 * @param canPrev تعطيل زر الشهر السابق عند أول شهر متاح.
 */
@Composable
fun MonthCapsule(
    monthKey: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    canNext: Boolean = true,
    canPrev: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = onPrev, enabled = canPrev) {
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "الشهر السابق")
        }
        Text(
            text = monthCapsuleLabel(monthKey),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        IconButton(onClick = onNext, enabled = canNext) {
            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "الشهر التالي")
        }
    }
}
