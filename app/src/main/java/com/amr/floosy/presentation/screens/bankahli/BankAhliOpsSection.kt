package com.amr.floosy.presentation.screens.bankahli

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.engine.OpLineEngine
import com.amr.floosy.presentation.components.FloosyFormat
import com.amr.floosy.presentation.components.MonthCapsule
import com.amr.floosy.presentation.components.OpLineMenu
import com.amr.floosy.presentation.components.OpTableRow
import com.amr.floosy.presentation.components.OpsTableHead
import com.amr.floosy.presentation.components.OpsTableRow
import com.amr.floosy.presentation.viewmodel.BankAhliViewModel
import com.amr.floosy.presentation.viewmodel.OpModeViewModel

private const val PAGE_SIZE = 20

/** تسمية نوع العملية كما يعرضها الجدول القديم (OpTableUi). */
private fun typeLabel(type: String): String =
    if (type.isBlank()) "—" else type

/** مبلغ موقّع: + للموجب والسالب بعلامته (نظير amountCell القديمة). */
private fun signedAmount(amount: Double): String =
    (if (amount >= 0.0) "+" else "") + FloosyFormat.money(amount)

/** خلية المرسل كما في OpTableUi.senderCell: 🔁 للمدفوع مقدمًا، 💬 إن وُجد نص رسالة، وإلا النص. */
private fun senderCell(op: BankAhliEngine.OpRow): String = when {
    op.sender == "\uD83D\uDD01" -> "\uD83D\uDD01"
    op.body.isNotBlank() -> "💬"
    op.sender.isBlank() -> "—"
    else -> op.sender
}

/** صف الرسالة المتضاربة (طابقت خصمًا وإضافة معًا) — نصير OpTableUi.errorRow. */
@Composable
private fun ErrorOpRow(op: BankAhliEngine.OpRow) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            "خطء في المعالجه حدد نوع الرساله",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
        if (op.body.isNotBlank()) {
            Text(
                op.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            op.dateTime.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * قسم عمليات الرسايل المحسوبة لكارت بنك الأهلي:
 * كبسولة الشهر (نظير CardMonthCapsule) + جدول (المرسل، التاريخ، الحساب، النوع، المبلغ)
 * مقسّم 20 صف في الصفحة مع الإجمالي المحسوب، وصفوف الخطأ، ونافذة نص الرسالة،
 * وقائمة وضع سطر «ت مدفوع مقدما»، وحالات التحميل والخطأ والفراغ.
 */
@Composable
fun BankAhliOpsSection(
    cardId: String,
    prepaid: Boolean = false,
    viewModel: BankAhliViewModel = hiltViewModel(),
) {
    val opsByCard by viewModel.opsByCard.collectAsStateWithLifecycle()
    val totalsByCard by viewModel.totalsByCard.collectAsStateWithLifecycle()
    val loading by viewModel.opsLoading.collectAsStateWithLifecycle()
    val error by viewModel.opsError.collectAsStateWithLifecycle()
    val modeVm: OpModeViewModel = hiltViewModel()
    val modes by modeVm.modes.collectAsStateWithLifecycle()
    var page by remember(cardId) { mutableStateOf(0) }
    var selMonth by remember(cardId) { mutableStateOf("") }
    var selectedOp by remember { mutableStateOf<BankAhliEngine.OpRow?>(null) }

    LaunchedEffect(cardId) { viewModel.refresh() }

    val ops = opsByCard[cardId].orEmpty()
    val total = totalsByCard[cardId]
    // شهور الكارت (الأحدث أولًا) كما تجمعها الشاشة القديمة من dateTime.
    val months = remember(ops) {
        ops.map { OpLineEngine.monthOf(it.dateTime) }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedDescending()
    }
    LaunchedEffect(months) {
        if (selMonth.isBlank() || selMonth !in months) selMonth = months.firstOrNull().orEmpty()
    }
    val visibleOps = if (selMonth.isBlank()) ops
    else ops.filter { OpLineEngine.monthOf(it.dateTime) == selMonth }
    val pageCount = if (visibleOps.isEmpty()) 1 else (visibleOps.size + PAGE_SIZE - 1) / PAGE_SIZE
    val safePage = page.coerceIn(0, pageCount - 1)
    val monthIdx = months.indexOf(selMonth)
    val monthExpense = if (prepaid) {
        visibleOps.filter { it.amount < 0.0 && !it.error }.sumOf { -it.amount }
    } else 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "حركات الرسايل المحسوبة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (total != null) "الإجمالي: ${BankAhliEngine.formatMoney(total)}" else "الإجمالي: —",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))

            // ─── كبسولة الشهر: الشهر المختار يفلتر جدول العمليات ───
            if (months.isNotEmpty()) {
                MonthCapsule(
                    monthKey = selMonth,
                    onPrev = {
                        if (monthIdx >= 0 && monthIdx < months.lastIndex) {
                            selMonth = months[monthIdx + 1]
                            page = 0
                        }
                    },
                    onNext = {
                        if (monthIdx > 0) {
                            selMonth = months[monthIdx - 1]
                            page = 0
                        }
                    },
                    canNext = monthIdx > 0,
                    canPrev = monthIdx in 0 until months.lastIndex,
                )
                Spacer(Modifier.height(4.dp))
            }

            // ─── المدفوع مقدمًا: مجموع الحركات السالبة في الشهر المختار ───
            if (prepaid && visibleOps.isNotEmpty()) {
                Text(
                    "مصروفات الشهر: ${FloosyFormat.money(monthExpense)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(4.dp))
            }

            when {
                loading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                !error.isNullOrBlank() -> {
                    Text(
                        error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                ops.isEmpty() -> {
                    Text(
                        "لا توجد عمليات محسوبة من الرسايل",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                visibleOps.isEmpty() -> {
                    Text(
                        "لا توجد عمليات في هذا الشهر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Text(
                        "عدد العمليات: ${visibleOps.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    val start = safePage * PAGE_SIZE
                    val pageOps = visibleOps.drop(start).take(PAGE_SIZE)
                    OpsTableHead()
                    for (op in pageOps) {
                        if (op.error) {
                            ErrorOpRow(op)
                        } else {
                            val opKey = OpLineEngine.opKey(op.dateTime, op.amount, op.type)
                            val isTransferRow = op.type == BankAhliEngine.TYPE_PREPAID_TRANSFER
                            val mode = if (isTransferRow) {
                                modes.firstOrNull {
                                    it.id == OpLineEngine.modeId(BankAhliEngine.BANK_KEY, opKey)
                                }?.mode ?: OpLineEngine.MODE_NORMAL
                            } else {
                                OpLineEngine.MODE_NORMAL
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedOp = op },
                                ) {
                                    OpsTableRow(
                                        OpTableRow(
                                            sender = senderCell(op),
                                            date = op.dateTime.ifBlank { "—" },
                                            account = op.account.ifBlank { "—" },
                                            type = typeLabel(op.type),
                                            amount = if (mode == OpLineEngine.MODE_HIDDEN) {
                                                "—"
                                            } else {
                                                signedAmount(op.amount)
                                            },
                                        )
                                    )
                                }
                                // قائمة وضع السطر لعمليات «ت مدفوع مقدما» (عرض/إخفاء بدون احتساب)
                                if (isTransferRow) {
                                    OpLineMenu(
                                        currentMode = mode,
                                        onSelected = { newMode ->
                                            modeVm.setMode(BankAhliEngine.BANK_KEY, opKey, newMode)
                                            viewModel.refresh()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (pageCount > 1) {
                        HorizontalDivider()
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { if (safePage > 0) page = safePage - 1 },
                                enabled = safePage > 0,
                            ) { Text("السابق") }
                            Text(
                                "${safePage + 1} / $pageCount",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(
                                onClick = { if (safePage < pageCount - 1) page = safePage + 1 },
                                enabled = safePage < pageCount - 1,
                            ) { Text("التالي") }
                        }
                    }
                }
            }
        }
    }

    // ─── نافذة نص الرسالة (نظير OpTableUi.showMsg) ───
    selectedOp?.let { op ->
        val senderText = op.sender.ifBlank { "—" }
        val accountText = op.account.ifBlank { "—" }
        AlertDialog(
            onDismissRequest = { selectedOp = null },
            title = { Text("نص الرسالة") },
            text = {
                Text(
                    "المرسل: $senderText\n" +
                        "الحساب: $accountText\n" +
                        "التاريخ: ${op.dateTime}\n" +
                        "النوع: ${op.type}\n" +
                        "المبلغ: ${BankAhliEngine.formatMoney(op.amount)}\n\n" +
                        op.body
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedOp = null }) { Text("تمام") }
            },
        )
    }
}
