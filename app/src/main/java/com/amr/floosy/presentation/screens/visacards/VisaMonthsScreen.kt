package com.amr.floosy.presentation.screens.visacards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.OpLineEngine
import com.amr.floosy.domain.engine.VisaMonthEngine
import com.amr.floosy.presentation.components.MonthCapsule
import com.amr.floosy.presentation.components.OpLineMenu
import com.amr.floosy.presentation.viewmodel.OpModeViewModel
import com.amr.floosy.presentation.viewmodel.OpMonthViewModel
import com.amr.floosy.presentation.viewmodel.VisaMonthViewModel

/** عملية معدة للنقل لشهر آخر (تفتح نافذة اختيار الشهر). */
private data class PendingMove(
    val opKey: String,
    val originalMonth: String,
    val currentMonth: String,
    val overrideMonth: String?,
)

/**
 * كشف حساب الفيزا الشهري (استعادة VisaMonthStore القديم): تنقّل بين الأشهر،
 * ملخص الشهر (خصم/إضافة/صافي)، وصفوف العمليات المحسوبة حيًّا من الرسايل.
 * تجاوز الشهر (OpMonth) يُطبَّق في التجميع: صف يظهر في شهر effectiveMonth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaMonthsScreen(
    cardId: String,
    onBack: () -> Unit,
    viewModel: VisaMonthViewModel = hiltViewModel(),
) {
    val card by viewModel.card.collectAsStateWithLifecycle()
    val allRows by viewModel.allRows.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val debtByMonth by viewModel.debtByMonth.collectAsStateWithLifecycle()

    val opVm: OpModeViewModel = hiltViewModel()
    val opModes by opVm.modes.collectAsStateWithLifecycle()
    val modeMap = remember(opModes) { opModes.associate { it.id to it.mode } }

    val monthVm: OpMonthViewModel = hiltViewModel()
    val overrides by monthVm.overrides.collectAsStateWithLifecycle()
    val overrideMap = remember(overrides) {
        overrides.filter { it.month.isNotBlank() }.associate { it.id to it.month }
    }

    LaunchedEffect(cardId) { viewModel.load(cardId) }

    // ─── التجميع بالشهر الفعلي (تجاوز الشهر إن وجد، وإلا شهر التاريخ) ───
    val effectiveByMonth: Map<String, List<VisaMonthEngine.VisaMonthRow>> =
        remember(allRows, overrideMap, cardId) {
            val grouped = sortedMapOf<String, MutableList<VisaMonthEngine.VisaMonthRow>>()
            for (row in allRows) {
                val opKey = OpLineEngine.opKey(row.dateTime, row.amount, row.type)
                val overrideMonth = overrideMap[OpLineEngine.monthId(cardId, opKey)]
                val month = OpLineEngine.effectiveMonth(row.dateTime, overrideMonth)
                if (month.isBlank()) continue
                grouped.getOrPut(month) { ArrayList() }.add(row)
            }
            grouped.mapValues { (_, list) -> list.sortedByDescending { it.stamp } }
        }
    val months = remember(effectiveByMonth) { effectiveByMonth.keys.toList() }

    var selectedMonth by remember(cardId) { mutableStateOf("") }
    LaunchedEffect(cardId, months) {
        if (selectedMonth !in months) {
            selectedMonth = months.lastOrNull().orEmpty()
        }
    }

    val rows = effectiveByMonth[selectedMonth].orEmpty()

    // الوضع 2 = إخفاء السطر؛ الوضع 1 يظل ظاهرًا لكن خارج المجاميع.
    val visibleRows = remember(rows, modeMap, cardId) {
        rows.filter { r ->
            val key = OpLineEngine.opKey(r.dateTime, r.amount, r.type)
            val mode = modeMap[OpLineEngine.modeId(cardId, key)] ?: OpLineEngine.MODE_NORMAL
            OpLineEngine.isVisible(mode)
        }
    }
    val shownSummary = remember(rows, modeMap, selectedMonth, cardId) {
        val counted = rows.filter { r ->
            val key = OpLineEngine.opKey(r.dateTime, r.amount, r.type)
            val mode = modeMap[OpLineEngine.modeId(cardId, key)] ?: OpLineEngine.MODE_NORMAL
            OpLineEngine.isCounted(mode)
        }
        VisaMonthEngine.summarize(selectedMonth, counted)
    }
    // صندوق المديونية والرصيد الحالي (نظير VisaMonthStore.debt + showCur القديم)
    val monthDebt = remember(debtByMonth, selectedMonth) {
        VisaMonthEngine.debtForMonth(debtByMonth, selectedMonth)
    }
    val monthBalance = remember(monthDebt, shownSummary, rows) {
        VisaMonthEngine.currentBalance(monthDebt, shownSummary.net, rows.isNotEmpty())
    }

    var moveTarget by remember(cardId) { mutableStateOf<PendingMove?>(null) }
    var detailRow by remember(cardId) { mutableStateOf<VisaMonthEngine.VisaMonthRow?>(null) }

    val monthIndex = months.indexOf(selectedMonth)
    val canPrev = monthIndex > 0
    val canNext = monthIndex in 0 until months.lastIndex
    val fallbackMonthKey = remember {
        VisaMonthEngine.monthKey(VisaMonthEngine.currentMonth())
    }
    val capsuleMonth = selectedMonth.ifBlank { fallbackMonthKey }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val name = card?.name.orEmpty()
                    Text(
                        if (name.isBlank()) "كشف الفيزا الشهري" else "كشف $name",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "تحديث")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // ─── التنقل بين الأشهر (كبسولة الشهر — CardMonthCapsule القديمة) ───
            MonthCapsule(
                monthKey = capsuleMonth,
                onPrev = {
                    if (monthIndex > 0) selectedMonth = months[monthIndex - 1]
                },
                onNext = {
                    if (monthIndex >= 0 && monthIndex < months.lastIndex) {
                        selectedMonth = months[monthIndex + 1]
                    }
                },
                canNext = canNext,
                canPrev = canPrev,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            // ─── إشعار الفوترة لما تكون بداية الفترة غير محددة ───
            if (notice.isNotBlank()) {
                Text(
                    notice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // ─── تعذر قراءة الرسايل مع وجود أشهر محفوظة: نعرض المحفوظ مع تنبيه ───
            if (error != null && allRows.isNotEmpty()) {
                Text(
                    "تعذر تحديث كشف الرسايل: ${error.orEmpty()} — نعرض الأشهر المحفوظة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // ─── ملخص الشهر: الخصم والإضافة والصافي ───
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "ملخص الشهر",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    SummaryRow(
                        label = "إجمالي الخصم",
                        value = VisaMonthEngine.formatMoney(shownSummary.debit),
                        highlighted = true,
                    )
                    Spacer(Modifier.height(4.dp))
                    SummaryRow(
                        label = "إجمالي الإضافة",
                        value = VisaMonthEngine.formatMoney(shownSummary.credit),
                        highlighted = false,
                    )
                    Spacer(Modifier.height(4.dp))
                    SummaryRow(
                        label = "الصافي",
                        value = VisaMonthEngine.formatMoney(shownSummary.net),
                        highlighted = false,
                    )
                    Spacer(Modifier.height(4.dp))
                    SummaryRow(
                        label = "المديونية",
                        value = VisaMonthEngine.debtText(monthDebt),
                        highlighted = monthDebt != null,
                    )
                    Spacer(Modifier.height(4.dp))
                    SummaryRow(
                        label = "الرصيد الحالي",
                        value = VisaMonthEngine.balanceText(monthBalance),
                        highlighted = monthBalance != null && monthBalance < 0,
                    )
                    Spacer(Modifier.height(8.dp))
                    val extra = if (shownSummary.unknownCount > 0) " · غير محدد: ${shownSummary.unknownCount}" else ""
                    Text(
                        "عدد العمليات: ${shownSummary.count}$extra",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when {
                loading && allRows.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error != null && allRows.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "تعذر تحميل الكشف: ${error.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.reload() }) { Text("إعادة المحاولة") }
                    }
                }

                rows.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "لا توجد عمليات لهذا الشهر",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    if (visibleRows.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "لا توجد عمليات معروضة لهذا الشهر",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(visibleRows) { row ->
                                val opKey = OpLineEngine.opKey(row.dateTime, row.amount, row.type)
                                val mode = modeMap[OpLineEngine.modeId(cardId, opKey)] ?: OpLineEngine.MODE_NORMAL
                                val overrideMonth = overrideMap[OpLineEngine.monthId(cardId, opKey)]
                                    ?.takeIf { it.isNotBlank() }
                                VisaMonthRowItem(
                                    row = row,
                                    mode = mode,
                                    overrideMonth = overrideMonth,
                                    onSelected = { newMode -> opVm.setMode(cardId, opKey, newMode) },
                                    onMoveMonth = {
                                        moveTarget = PendingMove(
                                            opKey = opKey,
                                            originalMonth = OpLineEngine.monthOf(row.dateTime),
                                            currentMonth = selectedMonth,
                                            overrideMonth = overrideMonth,
                                        )
                                    },
                                    onRestoreMonth = { monthVm.clearMonth(cardId, opKey) },
                                    onShowDetail = { detailRow = row },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pending = moveTarget
    if (pending != null) {
        val movedTo = pending.overrideMonth
        var monthInput by remember(pending.opKey) { mutableStateOf(pending.currentMonth) }
        var monthError by remember(pending.opKey) { mutableStateOf("") }
        val applyTarget: (String) -> Unit = { target ->
            if (target == pending.originalMonth) {
                monthVm.clearMonth(cardId, pending.opKey)
            } else {
                monthVm.setMonth(cardId, pending.opKey, target)
            }
            moveTarget = null
        }

        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("نقل العملية لشهر آخر") },
            text = {
                Column {
                    Text(
                        "الشهر الأصلي: ${VisaMonthEngine.monthLabelKey(pending.originalMonth).ifBlank { pending.originalMonth }}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (movedTo != null) {
                        Text(
                            "منقولة حاليًا إلى: ${VisaMonthEngine.monthLabelKey(movedTo).ifBlank { movedTo }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                applyTarget(OpLineEngine.shiftMonth(pending.currentMonth, -1))
                            },
                        ) { Text("الشهر السابق") }
                        OutlinedButton(
                            onClick = {
                                applyTarget(OpLineEngine.shiftMonth(pending.currentMonth, 1))
                            },
                        ) { Text("الشهر التالي") }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = monthInput,
                        onValueChange = {
                            monthInput = it
                            monthError = ""
                        },
                        label = { Text("الشهر (yyyy-MM)") },
                        isError = monthError.isNotBlank(),
                        supportingText = {
                            if (monthError.isNotBlank()) Text(monthError)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (movedTo != null) {
                        TextButton(onClick = {
                            monthVm.clearMonth(cardId, pending.opKey)
                            moveTarget = null
                        }) { Text("إرجاع للشهر الأصلي") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ref = VisaMonthEngine.parseMonthKey(monthInput.trim())
                    if (ref == null) {
                        monthError = "اكتب الشهر بصيغة yyyy-MM"
                    } else {
                        applyTarget(VisaMonthEngine.monthKey(ref))
                    }
                }) { Text("نقل") }
            },
            dismissButton = {
                TextButton(onClick = { moveTarget = null }) { Text("إلغاء") }
            },
        )
    }

    // ─── نص الرسالة الكامل (نظير OpTableUi.showMsgVisa القديم) ───
    val detail = detailRow
    if (detail != null) {
        val opKey = OpLineEngine.opKey(detail.dateTime, detail.amount, detail.type)
        val overrideMonth = overrideMap[OpLineEngine.monthId(cardId, opKey)]
            ?.takeIf { it.isNotBlank() }
        val originalMonth = OpLineEngine.monthOf(detail.dateTime)
        val movedFrom = if (overrideMonth != null && overrideMonth != originalMonth) {
            VisaMonthEngine.monthLabelKey(originalMonth).ifBlank { originalMonth }
        } else null
        AlertDialog(
            onDismissRequest = { detailRow = null },
            title = { Text("نص الرسالة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("المرسل: ${detail.sender.ifBlank { "—" }}")
                    Text("الحساب: ${detail.account.ifBlank { "—" }}")
                    Text("التاريخ: ${detail.dateTime}")
                    Text("النوع: ${detail.type.ifBlank { "غير محدد" }}")
                    if (movedFrom != null) Text("منقولة من شهر: $movedFrom")
                    Text("المبلغ: ${VisaMonthEngine.formatMoney(detail.amount)}")
                    Spacer(Modifier.height(8.dp))
                    Text(detail.body, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            moveTarget = PendingMove(
                                opKey = opKey,
                                originalMonth = originalMonth,
                                currentMonth = selectedMonth,
                                overrideMonth = overrideMonth,
                            )
                            detailRow = null
                        }) { Text("نقل للشهر السابق") }
                        TextButton(onClick = {
                            moveTarget = PendingMove(
                                opKey = opKey,
                                originalMonth = originalMonth,
                                currentMonth = selectedMonth,
                                overrideMonth = overrideMonth,
                            )
                            detailRow = null
                        }) { Text("نقل لشهر آخر") }
                        if (overrideMonth != null) {
                            TextButton(onClick = {
                                monthVm.clearMonth(cardId, opKey)
                                detailRow = null
                            }) { Text("إرجاع للشهر الأصلي") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailRow = null }) { Text("تمام") }
            },
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlighted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MoveMonthMenu(
    hasOverride: Boolean,
    onMove: () -> Unit,
    onRestore: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = "نقل الشهر",
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("نقل لشهر آخر") },
                onClick = {
                    expanded = false
                    onMove()
                },
            )
            if (hasOverride) {
                DropdownMenuItem(
                    text = { Text("إرجاع للشهر الأصلي") },
                    onClick = {
                        expanded = false
                        onRestore()
                    },
                )
            }
        }
    }
}

@Composable
private fun VisaMonthRowItem(
    row: VisaMonthEngine.VisaMonthRow,
    mode: Int = OpLineEngine.MODE_NORMAL,
    overrideMonth: String? = null,
    onSelected: (Int) -> Unit = {},
    onMoveMonth: () -> Unit = {},
    onRestoreMonth: () -> Unit = {},
    onShowDetail: () -> Unit = {},
) {
    val originalMonth = OpLineEngine.monthOf(row.dateTime)
    val moved = !overrideMonth.isNullOrBlank() && overrideMonth != originalMonth
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onShowDetail),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                val title = row.merchant.ifBlank {
                    row.body.replace("\n", " ").trim().take(80)
                }
                Text(
                    title.ifBlank { "عملية" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    row.dateTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (row.sender.isNotBlank()) {
                    Text(
                        "المرسل: ${row.sender}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (moved) {
                    Text(
                        "منقولة من: ${VisaMonthEngine.monthLabelKey(originalMonth).ifBlank { originalMonth }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (OpLineEngine.isViewOnly(mode)) {
                    Text(
                        "بدون احتساب",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!row.isClassified) {
                    Text(
                        VisaMonthEngine.typeLabel(row.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Text(
                text = amountText(row),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    row.isCredit -> MaterialTheme.colorScheme.primary
                    row.isDebit -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            MoveMonthMenu(
                hasOverride = moved,
                onMove = onMoveMonth,
                onRestore = onRestoreMonth,
            )
            OpLineMenu(currentMode = mode, onSelected = onSelected)
        }
    }
}

private fun amountText(row: VisaMonthEngine.VisaMonthRow): String {
    val money = VisaMonthEngine.formatMoney(row.amount)
    return when {
        row.isCredit -> "+$money"
        row.isDebit -> "-$money"
        else -> money
    }
}
