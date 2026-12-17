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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.amr.floosy.presentation.viewmodel.VisaMonthViewModel

/**
 * كشف حساب الفيزا الشهري (استعادة VisaMonthStore القديم): تنقّل بين الأشهر،
 * ملخص الشهر (خصم/إضافة/صافي)، وصفوف العمليات المحسوبة حيًّا من الرسايل.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaMonthsScreen(
    cardId: String,
    onBack: () -> Unit,
    viewModel: VisaMonthViewModel = hiltViewModel(),
) {
    val card by viewModel.card.collectAsStateWithLifecycle()
    val months by viewModel.months.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val opVm: OpModeViewModel = hiltViewModel()
    val opModes by opVm.modes.collectAsStateWithLifecycle()
    val modeMap = remember(opModes) { opModes.associate { it.id to it.mode } }
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    LaunchedEffect(cardId) { viewModel.load(cardId) }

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
                onPrev = { viewModel.shiftMonth(-1) },
                onNext = { viewModel.shiftMonth(1) },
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
                loading && rows.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error != null -> {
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
                                VisaMonthRowItem(
                                    row = row,
                                    mode = mode,
                                    onSelected = { newMode -> opVm.setMode(cardId, opKey, newMode) },
                                )
                            }
                        }
                    }
                }
            }
        }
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
private fun VisaMonthRowItem(
    row: VisaMonthEngine.VisaMonthRow,
    mode: Int = OpLineEngine.MODE_NORMAL,
    onSelected: (Int) -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
