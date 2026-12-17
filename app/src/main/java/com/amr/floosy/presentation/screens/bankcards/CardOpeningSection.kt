package com.amr.floosy.presentation.screens.bankcards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.viewmodel.CardOpeningViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * قسم الرصيد الافتتاحي لكل كارت: رصيد البداية وتاريخ بدء الاحتساب مع الحفظ والمسح.
 * (نسخة Compose من OpeningStore / openingBody في PageSettingsActivity)
 */
@Composable
fun CardOpeningSection(
    scope: String,
    viewModel: CardOpeningViewModel = hiltViewModel(),
) {
    val opening by viewModel.opening.collectAsStateWithLifecycle()

    LaunchedEffect(scope) {
        viewModel.load(scope)
    }

    val openingBalance = opening?.balance ?: 0.0
    val openingStart = opening?.start ?: 0L
    var balanceText by remember(openingBalance) {
        mutableStateOf(
            if (openingBalance != 0.0) String.format(Locale.US, "%.2f", openingBalance) else ""
        )
    }
    var startText by remember(openingStart) {
        mutableStateOf(if (openingStart > 0L) formatOpeningDate(openingStart) else "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "الرصيد الافتتاحي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = balanceText,
                onValueChange = {
                    balanceText = it
                    error = null
                },
                label = { Text("رصيد البداية") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = startText,
                onValueChange = {
                    startText = it
                    error = null
                },
                label = { Text("تاريخ بدء الاحتساب (yyyy-MM-dd)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { msg ->
                Text(
                    msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    val balance = parseOpeningBalance(balanceText)
                    val start = parseOpeningStart(startText)
                    if (balance == null) {
                        error = "اكتب المبلغ بالأرقام"
                    } else if (start == null) {
                        error = "أدخل تاريخ صحيح بصيغة yyyy-MM-dd"
                    } else {
                        error = null
                        viewModel.save(start, balance)
                    }
                }) { Text("حفظ") }
                TextButton(onClick = {
                    error = null
                    balanceText = ""
                    startText = ""
                    viewModel.clear(scope)
                }) { Text("مسح") }
            }
            Text(
                if (openingStart > 0L) {
                    "تاريخ بدء الاحتساب: ${formatOpeningDate(openingStart)}"
                } else {
                    "تاريخ بدء الاحتساب: غير محدد"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatOpeningDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

private fun parseOpeningBalance(text: String): Double? {
    val t = text.trim().replace(",", "")
    if (t.isEmpty()) return 0.0
    return t.toDoubleOrNull()
}

private fun parseOpeningStart(text: String): Long? {
    val t = text.trim()
    if (t.isEmpty()) return 0L
    if (t.length != 10) return null
    return try {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        f.isLenient = false
        val d = f.parse(t) ?: return null
        if (d.time <= 0L) null else d.time
    } catch (_: Exception) {
        null
    }
}
