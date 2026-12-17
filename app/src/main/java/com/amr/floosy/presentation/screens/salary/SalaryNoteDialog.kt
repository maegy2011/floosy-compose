package com.amr.floosy.presentation.screens.salary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amr.floosy.domain.engine.InstallmentEngine

/**
 * نافذة ملاحظة الشهر (نسخة SalaryNotePop القديمة):
 * تعديل نص الملاحظة أو مسحه أو حفظه. الحفظ يمرّ إلى `onSave`، والنص الفارغ = مسح.
 */
@Composable
fun SalaryNoteDialog(
    year: Int,
    month: Int,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initial) { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ملاحظة ${InstallmentEngine.monthLabel(month)} $year") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("الملاحظة") },
                    placeholder = { Text("اكتب الملاحظة") },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { onSave("") }) {
                    Text("مسح", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
