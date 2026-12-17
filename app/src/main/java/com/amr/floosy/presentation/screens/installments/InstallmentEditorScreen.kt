package com.amr.floosy.presentation.screens.installments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.presentation.viewmodel.InstallmentViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentEditorScreen(
    cardId: String = "",
    planId: String? = null,
    onBack: () -> Unit = {},
    viewModel: InstallmentViewModel = hiltViewModel()
) {
    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val existing = remember(plans, planId) { plans.firstOrNull { it.id == planId } }

    LaunchedEffect(cardId) {
        if (cardId.isNotBlank()) viewModel.selectCard(cardId)
    }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var accountNo by remember { mutableStateOf(existing?.accountNo ?: "") }
    var amount by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var count by remember { mutableStateOf(existing?.count?.toString() ?: "1") }
    var firstDate by remember { mutableStateOf(existing?.firstDate ?: "") }
    var dueDay by remember { mutableStateOf(existing?.dueDay?.toString() ?: "1") }
    var kind by remember { mutableStateOf(existing?.kind ?: "ثابت") }
    var rate by remember { mutableStateOf(existing?.rate?.toString() ?: "0") }
    var dueMode by remember { mutableStateOf(existing?.dueMode ?: "ثابت") }

    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(if (planId == null) "إضافة تقسيط" else "تعديل تقسيط") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = accountNo, onValueChange = { accountNo = it }, label = { Text("رقم الحساب") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = count, onValueChange = { count = it }, label = { Text("العدد") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = firstDate,
                onValueChange = { firstDate = it },
                label = { Text("التاريخ الأول") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = { TextButton(onClick = { showDatePicker = true }) { Text("📅") } }
            )
            OutlinedTextField(value = dueDay, onValueChange = { dueDay = it }, label = { Text("يوم الاستحقاق") }, modifier = Modifier.fillMaxWidth())
            KindDropdown(kind, onKindChange = { kind = it })
            OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("النسبة %") }, modifier = Modifier.fillMaxWidth())
            DueModeDropdown(dueMode, onDueModeChange = { dueMode = it })
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val plan = InstallmentPlan(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        cardId = cardId,
                        name = name,
                        accountNo = accountNo,
                        amount = amount.toDoubleOrNull() ?: 0.0,
                        count = count.toIntOrNull() ?: 1,
                        firstDate = firstDate,
                        dueDay = dueDay.toIntOrNull() ?: 1,
                        kind = kind,
                        rate = rate.toDoubleOrNull() ?: 0.0,
                        posted = existing?.posted ?: 0,
                        dueMode = dueMode
                    )
                    if (existing == null) viewModel.add(plan) else viewModel.update(plan)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("حفظ") }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("تم") }
            }
        ) {
            DatePicker(state = remember { androidx.compose.material3.rememberDatePickerState() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KindDropdown(selected: String, onKindChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("ثابت", "متناقص")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("النوع") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = { onKindChange(opt); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueModeDropdown(selected: String, onDueModeChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("ثابت", "متغير")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("وضع الاستحقاق") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = { onDueModeChange(opt); expanded = false })
            }
        }
    }
}
