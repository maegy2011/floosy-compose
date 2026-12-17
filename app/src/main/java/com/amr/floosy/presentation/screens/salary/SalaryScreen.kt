package com.amr.floosy.presentation.screens.salary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.SalaryNote
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.presentation.viewmodel.SalaryMonth
import com.amr.floosy.presentation.viewmodel.SalaryViewModel
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryScreen(
    onBack: () -> Unit,
    viewModel: SalaryViewModel = hiltViewModel()
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val months by viewModel.months.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    var year by remember { mutableStateOf(InstallmentEngine.nowYear()) }
    var month by remember { mutableStateOf(InstallmentEngine.nowMonth()) }
    var showDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SalaryPost?>(null) }
    var pendingDelete by remember { mutableStateOf<SalaryPost?>(null) }
    var confirmDeleteMonth by remember { mutableStateOf(false) }
    var showBatchEdit by remember { mutableStateOf(false) }
    var batchAmounts by remember { mutableStateOf(List(12) { "" }) }
    var batchDates by remember { mutableStateOf(List(12) { "" }) }
    var batchError by remember { mutableStateOf("") }

    val monthPosts = remember(posts, year, month) {
        posts.filter { belongsToMonth(it, year, month) }
            .sortedBy { InstallmentEngine.parseDate(it.dateTime) }
    }
    val monthTotal = remember(monthPosts) { monthPosts.sumOf { it.amount } }
    val label = "${InstallmentEngine.monthLabel(month)} $year"
    val noteKey = remember(year, month) { monthNoteKey(year, month) }
    val monthNote = remember(notes, noteKey) {
        notes.firstOrNull { it.key == noteKey }?.note.orEmpty()
    }
    // ملخص السنة + الشهور المعلّقة (تاريخ موجود بمبلغ صفر) — نفس SalaryCardUi.summary القديم.
    val yearPosts = remember(posts, year) { posts.filter { belongsToYear(it, year) } }
    val yearTotal = remember(yearPosts) { yearPosts.sumOf { kotlin.math.abs(it.amount) } }
    val yearPending = remember(yearPosts) {
        (0..11).count { m ->
            val p = yearPosts.firstOrNull { belongsToMonth(it, year, m) }
            p != null && p.amount == 0.0
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الراتب", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showDialog = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthNavigator(
                    label = label,
                    onPrev = {
                        if (month == 0) {
                            month = 11
                            year -= 1
                        } else {
                            month -= 1
                        }
                    },
                    onNext = {
                        if (month == 11) {
                            month = 0
                            year += 1
                        } else {
                            month += 1
                        }
                    }
                )
            }
            // ─── ملخص السنة (نظير SalaryCardUi.summary + yearPill القديم) ───
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { year -= 1 }) { Text("السنة السابقة") }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "سنة $year",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = { year += 1 },
                                enabled = year < InstallmentEngine.nowYear() + 1
                            ) { Text("السنة التالية") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إجمالي السنة", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    formatMoney(yearTotal),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (yearPending > 0) {
                                Text(
                                    "$yearPending شهر معلّق",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
            // ─── جدول الـ12 شهر (نظير SalaryTableUi + SalaryTableBar القديم) ───
            item {
                SalaryYearTable(
                    year = year,
                    posts = posts,
                    notes = notes,
                    onEditMonth = { m, existing ->
                        month = m
                        editing = existing
                        showDialog = true
                    },
                    onNote = { m ->
                        month = m
                        showNoteDialog = true
                    },
                    onDelete = { post -> pendingDelete = post },
                    onEditAll = {
                        val amts = MutableList(12) { "" }
                        val dts = MutableList(12) { "" }
                        for (i in 0..11) {
                            val p = posts.firstOrNull { belongsToMonth(it, year, i) }
                            if (p != null) {
                                amts[i] = p.amount.toString()
                                dts[i] = p.dateTime
                            }
                        }
                        batchAmounts = amts
                        batchDates = dts
                        batchError = ""
                        showBatchEdit = true
                    }
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إجمالي مرتب $label", style = MaterialTheme.typography.labelMedium)
                            Text(
                                formatMoney(monthTotal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("${monthPosts.size} سجل", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (monthNote.isNotBlank()) {
                            Text(
                                monthNote,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showNoteDialog = true }) {
                                Text("ملاحظة الشهر")
                            }
                        }
                    }
                }
            }
            if (monthPosts.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { confirmDeleteMonth = true }) {
                            Text("حذف مرتب الشهر", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (monthPosts.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "لا توجد سجلات راتب لهذا الشهر",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(monthPosts, key = { it.id }) { post ->
                    SalaryPostRow(
                        post = post,
                        onEdit = { editing = post; showDialog = true },
                        onDelete = { pendingDelete = post }
                    )
                }
            }
            if (months.isNotEmpty()) {
                item { Spacer(Modifier.height(8.dp)) }
                item {
                    Text(
                        "كل الشهور",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(months, key = { m -> "${m.year}-${m.month}" }) { m ->
                    MonthSummaryRow(
                        month = m,
                        selected = m.year == year && m.month == month,
                        onClick = {
                            year = m.year
                            month = m.month
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        SalaryDialog(
            initial = editing,
            defaultDateTime = defaultDateTime(year, month),
            onDismiss = { showDialog = false },
            onConfirm = { post ->
                viewModel.addOrUpdate(post)
                showDialog = false
            }
        )
    }

    if (showNoteDialog) {
        SalaryNoteDialog(
            year = year,
            month = month,
            initial = monthNote,
            onDismiss = { showNoteDialog = false },
            onSave = { text ->
                viewModel.saveNote(noteKey, year, month, text)
                showNoteDialog = false
            }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف سجل راتب") },
            text = { Text("تمسح سجل الراتب ${formatMoney(toDelete.amount)}؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteById(toDelete.id)
                    pendingDelete = null
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }

    if (confirmDeleteMonth) {
        AlertDialog(
            onDismissRequest = { confirmDeleteMonth = false },
            title = { Text("حذف مرتب الشهر") },
            text = { Text("مسح مرتب شهر $label كله؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMonthOfYear(year, month)
                    confirmDeleteMonth = false
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteMonth = false }) { Text("إلغاء") }
            }
        )
    }

    // ─── تعديل جدول السنة كله دفعة واحدة (نظير وضع التعديل + الحفظ الجماعي القديم) ───
    if (showBatchEdit) {
        AlertDialog(
            onDismissRequest = { showBatchEdit = false },
            title = { Text("تعديل جدول سنة $year") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (batchError.isNotBlank()) {
                        Text(
                            batchError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "اترك الخانتين فاضيتين لمسح الشهر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (i in 0..11) {
                        Text(
                            InstallmentEngine.monthLabel(i),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = batchDates[i],
                                onValueChange = { v ->
                                    batchDates = batchDates.toMutableList().also { it[i] = v }
                                },
                                label = { Text("التاريخ") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = batchAmounts[i],
                                onValueChange = { v ->
                                    batchAmounts = batchAmounts.toMutableList().also { it[i] = v }
                                },
                                label = { Text("المرتب") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val existingList = List(12) { i ->
                        posts.firstOrNull { belongsToMonth(it, year, i) }
                    }
                    val targetList = MutableList<SalaryPost?>(12) { null }
                    var bad = false
                    for (i in 0..11) {
                        val ex = existingList[i]
                        val dt = batchDates[i].trim()
                        val am = batchAmounts[i].trim()
                        if (dt.isEmpty() && am.isEmpty()) {
                            targetList[i] = null
                            continue
                        }
                        val value = if (am.isEmpty()) null else am.toDoubleOrNull()
                        if (dt.isEmpty() || value == null) {
                            bad = true
                            break
                        }
                        val normalized = normalizeSalaryDate(dt)
                        if (InstallmentEngine.parseDate(normalized) <= 0L) {
                            bad = true
                            break
                        }
                        targetList[i] = if (ex != null) {
                            ex.copy(amount = value, dateTime = normalized)
                        } else {
                            SalaryPost(amount = value, dateTime = normalized)
                        }
                    }
                    if (bad) {
                        batchError = "راجع التاريخ (yyyy-MM-dd HH:mm) والمبلغ"
                    } else {
                        for (i in 0..11) {
                            val ex = existingList[i]
                            val target = targetList[i]
                            if (ex != null && target == null) {
                                viewModel.deleteById(ex.id)
                            } else if (target != null) {
                                viewModel.addOrUpdate(target)
                            }
                        }
                        batchError = ""
                        showBatchEdit = false
                    }
                }) { Text("حفظ الكل") }
            },
            dismissButton = {
                TextButton(onClick = { showBatchEdit = false }) { Text("إلغاء") }
            }
        )
    }
}

/**
 * جدول الـ12 شهر للسنة: الشهر والتاريخ والمرتب وملاحظة وحذف.
 * الضغط على الصف يفتح تعديل الشهر، وزر التعديل يفتح تعديل الجدول كله دفعة واحدة.
 */
@Composable
private fun SalaryYearTable(
    year: Int,
    posts: List<SalaryPost>,
    notes: List<SalaryNote>,
    onEditMonth: (Int, SalaryPost?) -> Unit,
    onNote: (Int) -> Unit,
    onDelete: (SalaryPost) -> Unit,
    onEditAll: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "جدول سنة $year",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEditAll) { Text("تعديل الجدول") }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("الشهر", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
                Text("التاريخ", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.4f))
                Text("المرتب", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
                Text("ملاحظة", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.6f))
                Text("حذف", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.6f))
            }
            for (i in 0..11) {
                val post = posts.firstOrNull { belongsToMonth(it, year, i) }
                val hasNote = notes.firstOrNull { it.key == monthNoteKey(year, i) }
                    ?.note?.isNotBlank() == true
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onEditMonth(i, post) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        InstallmentEngine.monthLabel(i),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        post?.dateTime?.take(16)?.ifBlank { "—" } ?: "—",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1.4f)
                    )
                    Text(
                        if (post == null || post.amount == 0.0) "—" else formatMoney(post.amount),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (post == null || post.amount == 0.0) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                    IconButton(
                        onClick = { onNote(i) },
                        modifier = Modifier.weight(0.6f)
                    ) {
                        Icon(
                            if (hasNote) Icons.Filled.Edit else Icons.Filled.Add,
                            contentDescription = "ملاحظة شهر ${InstallmentEngine.monthLabel(i)}",
                            tint = if (hasNote) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { if (post != null) onDelete(post) },
                        enabled = post != null,
                        modifier = Modifier.weight(0.6f)
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "حذف مرتب شهر ${InstallmentEngine.monthLabel(i)}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigator(
    label: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onNext) { Text("التالي") }
            Spacer(Modifier.weight(1f))
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onPrev) { Text("السابق") }
        }
    }
}

@Composable
private fun SalaryPostRow(
    post: SalaryPost,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatMoney(post.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(post.dateTime, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "تعديل")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف")
            }
        }
    }
}

@Composable
private fun MonthSummaryRow(
    month: SalaryMonth,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(month.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                formatMoney(month.total),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SalaryDialog(
    initial: SalaryPost?,
    defaultDateTime: String,
    onDismiss: () -> Unit,
    onConfirm: (SalaryPost) -> Unit
) {
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var dateTime by remember { mutableStateOf(initial?.dateTime ?: defaultDateTime) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة راتب" else "تعديل راتب") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateTime,
                    onValueChange = { dateTime = it },
                    label = { Text("التاريخ (yyyy-MM-dd HH:mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { showDatePicker = true }) { Text("📅") }
                    }
                )
                error?.let { msg ->
                    Text(
                        msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = amount.trim().toDoubleOrNull()
                if (value == null) {
                    error = "أدخل مبلغ صحيح"
                    return@TextButton
                }
                if (InstallmentEngine.parseDate(dateTime) <= 0L) {
                    error = "أدخل تاريخ صحيح"
                    return@TextButton
                }
                error = null
                onConfirm(
                    SalaryPost(
                        id = initial?.id ?: 0L,
                        amount = value,
                        dateTime = InstallmentEngine.flat(dateTime)
                    )
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = remember { dateToUtcMillis(dateTime) }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        dateTime = utcMillisToDate(millis)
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

private fun belongsToMonth(post: SalaryPost, year: Int, month: Int): Boolean {
    val t = InstallmentEngine.parseDate(post.dateTime)
    if (t <= 0L) return false
    val cal = Calendar.getInstance()
    cal.timeInMillis = t
    return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
}

private fun belongsToYear(post: SalaryPost, year: Int): Boolean {
    val t = InstallmentEngine.parseDate(post.dateTime)
    if (t <= 0L) return false
    val cal = Calendar.getInstance()
    cal.timeInMillis = t
    return cal.get(Calendar.YEAR) == year
}

/** تاريخ بدون ساعة يكمّل 12:00 زي DateTimeUi.flat القديم. */
private fun normalizeSalaryDate(raw: String): String {
    val v = raw.trim()
    return if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(v)) "$v 12:00" else v
}

private fun defaultDateTime(year: Int, month: Int): String {
    val now = Calendar.getInstance()
    if (now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == month) {
        return InstallmentEngine.fmt(now.timeInMillis, InstallmentEngine.FMT)
    }
    return String.format(Locale.US, "%04d-%02d-01 12:00", year, month + 1)
}

private fun formatMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)

/** مفتاح ملاحظة الشهر بصيغة yyyy-MM (الشهر بصفر-الأساس في الواجهة). */
private fun monthNoteKey(year: Int, month: Int): String =
    String.format(Locale.US, "%04d-%02d", year, month + 1)

private fun utcMillisToDate(millis: Long): String {
    val f = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(Date(millis)) + " 12:00"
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
