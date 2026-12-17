package com.amr.floosy.presentation.screens.installments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.presentation.viewmodel.InstallmentViewModel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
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

    var name by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var positive by remember { mutableStateOf(true) }
    var count by remember { mutableStateOf("1") }
    var firstDate by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("1") }
    var kind by remember { mutableStateOf("ثابت") }
    var rate by remember { mutableStateOf("0") }
    var dueMode by remember { mutableStateOf("ثابت") }
    var loaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    // تحميل بيانات الخطة الموجودة أول ما توصل من قاعدة البيانات
    LaunchedEffect(existing?.id) {
        val e = existing
        if (e != null && !loaded) {
            name = e.name
            accountNo = e.accountNo
            amount = kotlin.math.abs(e.amount).toString()
            positive = e.amount >= 0
            count = e.count.toString()
            firstDate = e.firstDate
            dueDay = e.dueDay.toString()
            kind = if (InstallmentEngine.isDeclining(e)) "متناقص" else "ثابت"
            rate = e.rate.toString()
            dueMode = if (InstallmentEngine.isSalaryMode(e)) "مرتب" else "ثابت"
            loaded = true
        }
    }

    val salaryDates by viewModel.salaryDates.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (planId == null) "إضافة تقسيط" else "تعديل تقسيط") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم القسط") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = accountNo,
                onValueChange = { accountNo = it },
                label = { Text("رقم الحساب") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("قيمة القسط") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { positive = !positive }) {
                    Text(
                        if (positive) "+" else "-",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
            OutlinedTextField(
                value = count,
                onValueChange = { count = it },
                label = { Text("عدد الأقساط") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = firstDate,
                onValueChange = { firstDate = it },
                label = { Text("تاريخ أول قسط") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    TextButton(onClick = { showDatePicker = true }) { Text("📅") }
                }
            )
            KindDropdown(kind, onKindChange = { kind = it })
            if (kind == "متناقص") {
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text("قيمة التناقص") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text("طريقة الاستحقاق", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dueMode == "ثابت") {
                    Button(onClick = { dueMode = "ثابت" }) { Text("يوم ثابت") }
                } else {
                    OutlinedButton(onClick = { dueMode = "ثابت" }) { Text("يوم ثابت") }
                }
                if (dueMode == "مرتب") {
                    Button(onClick = { dueMode = "مرتب" }) { Text("جدول المرتب") }
                } else {
                    OutlinedButton(onClick = { dueMode = "مرتب" }) { Text("جدول المرتب") }
                }
            }
            if (dueMode == "مرتب") {
                val hint = salaryDayHint(firstDate, salaryDates)
                Text(
                    "يوم الاستحقاق من جدول المرتب: $hint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedTextField(
                    value = dueDay,
                    onValueChange = { dueDay = it },
                    label = { Text("يوم الاستحقاق (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            error?.let { msg ->
                Text(
                    msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val problem = validate(
                        cardId = existing?.cardId?.takeIf { it.isNotBlank() } ?: cardId,
                        amount = amount,
                        count = count,
                        dueMode = dueMode,
                        dueDay = dueDay,
                        kind = kind,
                        rate = rate,
                        firstDate = firstDate
                    )
                    if (problem != null) {
                        error = problem
                        return@Button
                    }
                    val amountValue = kotlin.math.abs(amount.trim().toDouble())
                    val signed = if (positive) amountValue else -amountValue
                    val plan = InstallmentPlan(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        cardId = existing?.cardId?.takeIf { it.isNotBlank() } ?: cardId,
                        name = name.trim(),
                        accountNo = accountNo.trim(),
                        amount = signed,
                        count = count.trim().toInt(),
                        firstDate = InstallmentEngine.flat(firstDate),
                        dueDay = (dueDay.trim().toIntOrNull() ?: 1).coerceIn(1, 31),
                        kind = kind,
                        rate = if (kind == "متناقص") {
                            rate.trim().toDoubleOrNull() ?: 0.0
                        } else {
                            0.0
                        },
                        posted = existing?.posted ?: 0,
                        dueMode = dueMode
                    )
                    error = null
                    if (existing == null) viewModel.add(plan) else viewModel.update(plan)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("حفظ") }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = remember { dateToUtcMillis(firstDate) }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        firstDate = utcMillisToDate(millis)
                    }
                    showDatePicker = false
                }) { Text("تم") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun validate(
    cardId: String,
    amount: String,
    count: String,
    dueMode: String,
    dueDay: String,
    kind: String,
    rate: String,
    firstDate: String
): String? {
    if (cardId.isBlank()) return "اختر كارت أولاً"
    val amountValue = amount.trim().toDoubleOrNull()
    // القديم (InstallmentFormKit.read) كان بيقبل الصفر عمدًا عشان السطر يظهر في الكشف.
    if (amountValue == null || amountValue < 0.0) return "أدخل مبلغ صحيح"
    val countValue = count.trim().toIntOrNull()
    if (countValue == null || countValue < 1) return "عدد الأقساط لازم 1 على الأقل"
    if (dueMode == "ثابت") {
        val day = dueDay.trim().toIntOrNull()
        if (day == null || day < 1 || day > 31) return "يوم الاستحقاق من 1 إلى 31"
    }
    if (kind == "متناقص") {
        val rateValue = rate.trim().toDoubleOrNull()
        if (rateValue == null || rateValue < 0.0) return "أدخل قيمة تناقص صحيحة"
    }
    if (InstallmentEngine.parseDay(firstDate) <= 0L) return "اختر تاريخ أول قسط صحيح"
    return null
}

private fun salaryDayHint(firstDate: String, salaryDates: List<String>): String {
    val t = InstallmentEngine.parseDate(firstDate)
    if (t <= 0L) return "—"
    val cal = Calendar.getInstance()
    cal.timeInMillis = t
    return InstallmentEngine.salaryDayLabel(
        salaryDates,
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH)
    )
}

private fun utcMillisToDate(millis: Long): String {
    val f = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(java.util.Date(millis)) + " 12:00"
}

private fun dateToUtcMillis(dt: String): Long? {
    val t = InstallmentEngine.parseDate(dt)
    if (t <= 0L) return null
    val cal = Calendar.getInstance()
    cal.timeInMillis = t
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.clear()
    utc.set(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH),
        0,
        0,
        0
    )
    return utc.timeInMillis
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
            label = { Text("نوع القسط") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = { onKindChange(opt); expanded = false }
                )
            }
        }
    }
}
