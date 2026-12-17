package com.amr.floosy.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee

/** أسماء شرائح دورة استحقاق المصاريف الإدارية — نفس ترتيب التطبيق القديم. */
private val ADMIN_FEE_MODES = listOf("شهري", "3 شهور", "6 شهور", "سنوي")

/**
 * محرر المصاريف الإدارية للكارت: مبلغ واحد ودورة استحقاق واحدة.
 * تُخصم مرة واحدة على المدة المختارة وبالسالب.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFeeSection(
    amount: Double,
    mode: Int,
    onSave: (Double, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var amountText by remember(amount) {
        mutableStateOf(if (amount > 0) String.format(java.util.Locale.US, "%.2f", amount) else "")
    }
    var modeIndex by remember(mode) { mutableStateOf(mode.coerceIn(0, ADMIN_FEE_MODES.lastIndex)) }
    var errorText by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("المصاريف الإدارية", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("المبلغ") },
            isError = errorText.isNotBlank(),
            supportingText = { if (errorText.isNotBlank()) Text(errorText) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ADMIN_FEE_MODES.forEachIndexed { index, label ->
                FilterChip(
                    selected = modeIndex == index,
                    onClick = { modeIndex = index },
                    label = { Text(label) },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "بتتخصم مرة واحدة على المدة المختارة، وبالسالب",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val value = amountText.trim().toDoubleOrNull()
            if (value == null) {
                errorText = "اكتب المبلغ بالأرقام"
            } else {
                errorText = ""
                onSave(value, modeIndex)
            }
        }) { Text("حفظ") }
    }
}

/**
 * محرر مصاريف التحويل لكل قاعدة رسائل: بدون / مبلغ ثابت / نسبة %.
 * الوضع محفوظ مع القاعدة (targetKey = معرّف القاعدة).
 */
@Composable
fun TransferFeeSection(
    rules: List<SmsRule>,
    fees: List<TransferFee>,
    onSave: (targetKey: String, mode: Int, value: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text("مصاريف التحويل", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
        if (rules.isEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "سجل فورمة خصم أو إضافة الأول من قواعد الرسائل عشان تضبط المصاريف",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        rules.forEach { rule ->
            val fee = fees.firstOrNull { it.targetKey == rule.id }
            TransferFeeRow(
                rule = rule,
                fee = fee,
                onSave = { mode, value -> onSave(rule.id, mode, value) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferFeeRow(
    rule: SmsRule,
    fee: TransferFee?,
    onSave: (mode: Int, value: Double) -> Unit,
) {
    val savedMode = fee?.mode ?: 0
    val savedValue = fee?.value ?: 0.0
    var modeIndex by remember(savedMode, rule.id) { mutableStateOf(savedMode.coerceIn(0, 2)) }
    var valueText by remember(savedValue, rule.id) {
        mutableStateOf(
            if (savedValue > 0) String.format(java.util.Locale.US, "%.2f", savedValue) else ""
        )
    }
    var errorText by remember { mutableStateOf("") }

    val title = (rule.kind.ifBlank { "قاعدة" }) + " — " + rule.text.trim().take(30)
    val modeNames = listOf("بدون", "مبلغ ثابت", "نسبة %")

    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modeNames.forEachIndexed { index, label ->
                FilterChip(
                    selected = modeIndex == index,
                    onClick = { modeIndex = index },
                    label = { Text(label) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = valueText,
            onValueChange = { valueText = it },
            label = { Text(if (modeIndex == 2) "النسبة %" else "المبلغ") },
            isError = errorText.isNotBlank(),
            supportingText = { if (errorText.isNotBlank()) Text(errorText) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Button(onClick = {
            val value = if (modeIndex == 0) 0.0 else valueText.trim().toDoubleOrNull()
            if (value == null) {
                errorText = "اكتب المبلغ بالأرقام"
            } else {
                errorText = ""
                onSave(modeIndex, value)
            }
        }) { Text("حفظ") }
    }
}
