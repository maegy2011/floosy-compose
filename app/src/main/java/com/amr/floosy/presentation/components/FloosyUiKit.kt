package com.amr.floosy.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * أدوات مشتركة (نظير UiKit / UiPager / Symbols القديمة) بصياغة Compose.
 */
object FloosyFormat {
    private val moneyFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

    /** تنسيق مبلغ بفواصل آلاف كما في الشاشات القديمة. */
    fun money(value: Double): String = moneyFormat.format(value)

    /** تحويل الأرقام العربية/الفارسية إلى أرقام لاتينية (مهم لمطابقة الرسائل). */
    fun latinDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            val c = when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                else -> ch
            }
            append(c)
        }
    }
}

/** شريط تنقل صفحات (نظير UiPager): 20 صف/صفحة في الجداول الطويلة. */
@Composable
fun PagerControls(
    page: Int,
    pageCount: Int,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pageCount <= 1) return
    val safe = page.coerceIn(0, pageCount - 1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = { onPage((safe - 1).coerceAtLeast(0)) },
            enabled = safe > 0,
        ) { Text("السابق") }
        Text(
            "${safe + 1} / $pageCount",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        TextButton(
            onClick = { onPage((safe + 1).coerceAtMost(pageCount - 1)) },
            enabled = safe + 1 < pageCount,
        ) { Text("التالي") }
    }
}
