package com.amr.floosy.presentation.screens.central

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.presentation.components.BalanceBox
import com.amr.floosy.presentation.components.FloosyFormat
import com.amr.floosy.presentation.components.MonthCapsule
import com.amr.floosy.presentation.components.OpTableRow
import com.amr.floosy.presentation.components.OpsTableHead
import com.amr.floosy.presentation.components.OpsTableRow
import com.amr.floosy.presentation.components.RefreshRow
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageBackground
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.CentralViewModel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CentralScreen(
    onBack: () -> Unit,
    onEditCard: (String) -> Unit = {},
    viewModel: CentralViewModel = hiltViewModel()
) {
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedCardId.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val manuals by viewModel.manuals.collectAsStateWithLifecycle()
    val opening by viewModel.opening.collectAsStateWithLifecycle()
    val salaryPosts by viewModel.salaryPosts.collectAsStateWithLifecycle()

    val today = remember { CentralEngine.currentMonth() }
    var ref by remember { mutableStateOf(today) }

    var showAddCard by remember { mutableStateOf(false) }
    var showAddRule by remember { mutableStateOf(false) }
    var showAddManual by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }
    var pendingManualDelete by remember { mutableStateOf<CentralManual?>(null) }
    var pendingRuleDelete by remember { mutableStateOf<CentralRule?>(null) }

    // أول كارت يُختار تلقائياً حتى يظهر جدول الشهر والقواعد والحركات
    LaunchedEffect(cards, selectedId) {
        if (selectedId.isNullOrBlank() && cards.isNotEmpty()) viewModel.selectCard(cards.first().id)
    }

    val openingBalance = opening?.balance ?: 0.0
    val openingStart = opening?.start ?: 0L

    val summary = remember(manuals, salaryPosts, ref, openingBalance, openingStart, refreshTick) {
        CentralEngine.monthSummary(manuals, salaryPosts, ref, openingBalance, openingStart)
    }
    val salaryDayText = remember(salaryPosts, ref) {
        CentralEngine.salaryDay(salaryPosts, ref)
    }
    val canNext = remember(ref, today) {
        ref.year < today.year || (ref.year == today.year && ref.month < today.month)
    }

    val pageColor = rememberPageColor(PageColors.CENTRAL)
    val pageBg = rememberPageBackground(PageColors.CENTRAL)

    // سحب أفقي على الكارت يقلب الشهر (نظير OnTouchListener في CentralBankActivity):
    // سحب لليمين = الشهر السابق، ولليسار = التالي مع التوقف عند آخر شهر مفتوح.
    val monthSwipe = Modifier.pointerInput(ref) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragCancel = { total = 0f },
            onDragEnd = {
                val threshold = 80.dp.toPx()
                if (total > threshold) {
                    ref = CentralEngine.shiftMonth(ref, -1)
                } else if (total < -threshold && canNext) {
                    ref = CentralEngine.shiftMonth(ref, 1)
                }
            },
            onHorizontalDrag = { _, dragAmount -> total += dragAmount },
        )
    }

    Scaffold(
        containerColor = pageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor)
                ),
                title = { Text("المركزي", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ─── صف التحديث ───
            item {
                RefreshRow(key = "central", onRefresh = { refreshTick++ })
            }

            // ─── الكروت ───
            item {
                Text("الكروت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(cards, key = { "card_${it.id}" }) { card ->
                Card(
                    onClick = { viewModel.selectCard(card.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (card.id == selectedId) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onEditCard(card.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "تعديل")
                        }
                        IconButton(onClick = { viewModel.deleteCard(card.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
            item {
                TextButton(onClick = { showAddCard = true }) { Text("+ إضافة كارت") }
            }

            // ─── التنقل بين الشهور ───
            item {
                Card(modifier = Modifier.fillMaxWidth().then(monthSwipe)) {
                    MonthCapsule(
                        monthKey = CentralEngine.monthKey(ref),
                        onPrev = { ref = CentralEngine.shiftMonth(ref, -1) },
                        onNext = { if (canNext) ref = CentralEngine.shiftMonth(ref, 1) },
                        canNext = canNext,
                    )
                }
            }

            // ─── بطاقة الشهر: الرصيد الحالي + السابق + حالة المرتب ───
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().then(monthSwipe),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        BalanceBox(label = "الرصيد الحالي", value = summary.total)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الرصيد السابق", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    CentralEngine.formatMoney(summary.previous),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الراتب", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    if (summary.hasSalary) "مسجل — يوم $salaryDayText" else "غير مسجل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (summary.hasSalary) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                        if (summary.salaryMissing) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "برجاء تسجيل راتب الشهر لإتمام العمليات",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            val monthName = CentralEngine.MONTHS.getOrNull(ref.month).orEmpty()
                            if (monthName.isNotBlank()) {
                                Text(
                                    "برجاء تسجيل مرتب شهر $monthName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // ─── جدول عمليات الشهر ───
            item {
                Text(
                    "عمليات ${CentralEngine.monthLabel(ref)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (summary.rows.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("لا توجد عمليات", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("لسه مفيش حركة في الفترة دي", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                item { OpsTableHead() }
                items(summary.rows) { row ->
                    OpsTableRow(
                        OpTableRow(
                            sender = row.purpose,
                            date = row.dateTime,
                            account = "",
                            type = row.type,
                            amount = FloosyFormat.money(row.amount)
                        )
                    )
                }
            }
            if (!selectedId.isNullOrBlank()) {
                item {
                    TextButton(onClick = { showAddManual = true }) { Text("+ إضافة حركة يدوية") }
                }
            }

            // ─── الحركات اليدوية لكل الشهور (حذف) ───
            if (!selectedId.isNullOrBlank() && manuals.isNotEmpty()) {
                item {
                    Text(
                        "كل الحركات اليدوية (${manuals.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(manuals.sortedByDescending { CentralEngine.manualStamp(it) }, key = { "man_${it.id}" }) { m ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    formatSigned(m.amount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    (if (m.purpose.isBlank()) "" else "${m.purpose}  •  ") +
                                        CentralEngine.oneLine(m.dateTime),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { pendingManualDelete = m }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }

            // ─── قواعد الرسائل ───
            if (!selectedId.isNullOrBlank()) {
                item {
                    Text(
                        "القواعد (${rules.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(rules, key = { "rule_${it.id}" }) { rule ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(rule.text, modifier = Modifier.weight(1f))
                            Text(
                                rule.kind,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (rule.kind.contains("خصم")) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { pendingRuleDelete = rule }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = { showAddRule = true }) { Text("+ إضافة قاعدة") }
                }
            }

            // ─── الإعدادات: الرصيد الافتتاحي وتاريخ البدء ───
            item {
                OpeningSettingsCard(
                    openingBalance = openingBalance,
                    openingStart = openingStart,
                    onSaveBalance = { viewModel.saveOpeningBalance(it) },
                    onSaveStart = { viewModel.saveOpeningStart(it) },
                    onClearBalance = { viewModel.clearOpeningBalance() },
                    onClearStart = { viewModel.clearOpeningStart() }
                )
            }
        }
    }

    if (showAddCard) {
        SimpleInputDialog(
            title = "إضافة كارت مركزي",
            label = "اسم الكارت",
            onDismiss = { showAddCard = false },
            onConfirm = { name ->
                viewModel.addCard(CentralCard(id = UUID.randomUUID().toString(), name = name))
                showAddCard = false
            }
        )
    }
    val cardId = selectedId
    if (showAddRule && cardId != null) {
        val cid: String = cardId
        RuleDialog(
            onDismiss = { showAddRule = false },
            onConfirm = { text, kind ->
                if (text.isNotBlank()) {
                    viewModel.addRule(
                        CentralRule(
                            id = UUID.randomUUID().toString(),
                            centralCardId = cid,
                            text = text.trim(),
                            kind = kind
                        )
                    )
                }
                showAddRule = false
            }
        )
    }
    if (showAddManual && cardId != null) {
        val cid: String = cardId
        ManualDialog(
            defaultDateTime = defaultMonthDateTime(ref, today),
            onDismiss = { showAddManual = false },
            onConfirm = { amount, purpose, dateTime ->
                viewModel.addManual(
                    CentralManual(
                        centralCardId = cid,
                        amount = amount,
                        purpose = purpose,
                        dateTime = dateTime,
                        stamp = System.currentTimeMillis()
                    )
                )
                showAddManual = false
            }
        )
    }

    // ─── تأكيد حذف الحركة اليدوية (نظير «تمسح الحركة دي؟») ───
    pendingManualDelete?.let { manual ->
        AlertDialog(
            onDismissRequest = { pendingManualDelete = null },
            title = { Text("حذف الحركة") },
            text = { Text("تمسح الحركة دي؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteManual(manual.id)
                    pendingManualDelete = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualDelete = null }) { Text("لأ") }
            }
        )
    }

    // ─── تأكيد حذف القاعدة (نظير «تمسح الرسالة دي؟») ───
    pendingRuleDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { pendingRuleDelete = null },
            title = { Text("حذف القاعدة") },
            text = { Text("تمسح الرسالة دي؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRule(rule.id)
                    pendingRuleDelete = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRuleDelete = null }) { Text("لأ") }
            }
        )
    }
}

// ─── كارت الإعدادات: الرصيد الافتتاحي وتاريخ البدء ───

@Composable
private fun OpeningSettingsCard(
    openingBalance: Double,
    openingStart: Long,
    onSaveBalance: (Double) -> Unit,
    onSaveStart: (Long) -> Unit,
    onClearBalance: () -> Unit,
    onClearStart: () -> Unit
) {
    var balanceText by remember(openingBalance) {
        mutableStateOf(if (openingBalance != 0.0) String.format(Locale.US, "%.2f", openingBalance) else "")
    }
    var startText by remember(openingStart) {
        mutableStateOf(
            if (openingStart > 0L) CentralEngine.fmt(openingStart, CentralEngine.FMT) else ""
        )
    }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var startError by remember { mutableStateOf<String?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "الإعدادات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text("الرصيد الافتتاحي", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it; balanceError = null },
                    label = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    if (balanceText.isBlank()) {
                        balanceError = null
                        onClearBalance()
                    } else {
                        val v = CentralEngine.parseAmount(balanceText)
                        if (v == null) {
                            balanceError = "اكتب المبلغ بالأرقام"
                        } else {
                            balanceError = null
                            onSaveBalance(v)
                        }
                    }
                }) { Text("حفظ") }
            }
            balanceError?.let { msg ->
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Text("تاريخ بدء الاحتساب", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it; startError = null },
                    label = { Text("yyyy-MM-dd HH:mm") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        TextButton(onClick = { showStartPicker = true }) { Text("📅") }
                    }
                )
                TextButton(onClick = {
                    if (startText.isBlank()) {
                        startError = null
                        onClearStart()
                    } else {
                        val t = CentralEngine.parseDate(startText)
                        if (t <= 0L) {
                            startError = "أدخل تاريخ صحيح"
                        } else {
                            startError = null
                            onSaveStart(t)
                        }
                    }
                }) { Text("حفظ") }
            }
            startError?.let { msg ->
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                if (openingStart > 0L) {
                    "البدء من: ${CentralEngine.fmt(openingStart, CentralEngine.FMT)}"
                } else {
                    "تاريخ البدء: غير محدد"
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showStartPicker) {
        DayPickerDialog(
            initialMillis = stampToUtcMillis(openingStart),
            onDismiss = { showStartPicker = false },
            onPick = { millis ->
                val stamp = utcMillisToLocalNoon(millis)
                startText = CentralEngine.fmt(stamp, CentralEngine.FMT)
                startError = null
                onSaveStart(stamp)
            }
        )
    }
}

// ─── نوافذ الإدخال ───

@Composable
private fun SimpleInputDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(label) }) },
        confirmButton = { TextButton(onClick = { onConfirm(value) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun RuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(CentralEngine.KIND_DEDUCT) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قاعدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("نص الرسالة") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == CentralEngine.KIND_DEDUCT,
                        onClick = { kind = CentralEngine.KIND_DEDUCT },
                        label = { Text("خصم") }
                    )
                    FilterChip(
                        selected = kind == CentralEngine.KIND_ADD,
                        onClick = { kind = CentralEngine.KIND_ADD },
                        label = { Text("اضافة") }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(text, kind) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ManualDialog(
    defaultDateTime: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var positive by remember { mutableStateOf(true) }
    var purpose by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf(defaultDateTime) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حركة يدوية") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; error = null },
                        label = { Text("المبلغ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = positive,
                        onClick = { positive = true },
                        label = { Text("+") }
                    )
                    FilterChip(
                        selected = !positive,
                        onClick = { positive = false },
                        label = { Text("−") }
                    )
                }
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("الغرض") },
                    placeholder = { Text("تحويل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateTime,
                    onValueChange = { dateTime = it; error = null },
                    label = { Text("التاريخ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { showPicker = true }) { Text("📅") }
                    }
                )
                error?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = CentralEngine.parseAmount(amountText)
                if (value == null || value <= 0.0) {
                    error = "اكتب المبلغ بالأرقام"
                    return@TextButton
                }
                if (CentralEngine.parseDate(dateTime) <= 0L) {
                    error = "أدخل تاريخ صحيح"
                    return@TextButton
                }
                error = null
                val signed = if (positive) value else -value
                onConfirm(
                    signed,
                    purpose.trim().ifEmpty { "تحويل" },
                    CentralEngine.flat(dateTime)
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )

    if (showPicker) {
        DayPickerDialog(
            initialMillis = dateToUtcMillis(dateTime),
            onDismiss = { showPicker = false },
            onPick = { millis ->
                dateTime = utcMillisToDateStr(millis) + " 12:00"
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(
    initialMillis: Long?,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onPick(it) }
                onDismiss()
            }) { Text("تم") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    ) {
        DatePicker(state = pickerState)
    }
}

// ─── أدوات مساعدة ───

private fun formatSigned(v: Double): String {
    val sgn = if (v < 0) "− " else "+ "
    return sgn + CentralEngine.formatMoney(Math.abs(v))
}

private fun defaultMonthDateTime(ref: CentralEngine.MonthRef, today: CentralEngine.MonthRef): String {
    if (ref == today) return CentralEngine.now()
    return String.format(Locale.US, "%04d-%02d-01 12:00", ref.year, ref.month + 1)
}

private fun utcMillisToDateStr(millis: Long): String {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.timeInMillis = millis
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        utc.get(Calendar.YEAR),
        utc.get(Calendar.MONTH) + 1,
        utc.get(Calendar.DAY_OF_MONTH)
    )
}

/** منتصف نهار اليوم المختار بالتوقيت المحلي — يتجنب مشاكل الحدود بين المناطق الزمنية. */
private fun utcMillisToLocalNoon(millis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.timeInMillis = millis
    val cal = Calendar.getInstance()
    cal.clear()
    cal.set(
        utc.get(Calendar.YEAR),
        utc.get(Calendar.MONTH),
        utc.get(Calendar.DAY_OF_MONTH),
        12,
        0,
        0
    )
    return cal.timeInMillis
}

private fun dateToUtcMillis(dt: String): Long? {
    val t = CentralEngine.parseDate(dt)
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

private fun stampToUtcMillis(t: Long): Long? {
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
