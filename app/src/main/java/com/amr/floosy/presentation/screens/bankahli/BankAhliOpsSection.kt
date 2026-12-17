package com.amr.floosy.presentation.screens.bankahli

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.presentation.components.FloosyFormat
import com.amr.floosy.presentation.components.OpTableRow
import com.amr.floosy.presentation.components.OpsTableHead
import com.amr.floosy.presentation.components.OpsTableRow
import com.amr.floosy.presentation.viewmodel.BankAhliViewModel

private const val PAGE_SIZE = 20

/** تسمية نوع العملية كما يعرضها الجدول القديم (OpTableUi). */
private fun typeLabel(type: String): String =
    if (type.isBlank()) "—" else type

/** مبلغ موقّع: + للموجب والسالب بعلامته (نظير amountCell القديمة). */
private fun signedAmount(amount: Double): String =
    (if (amount >= 0.0) "+" else "") + FloosyFormat.money(amount)

/**
 * قسم عمليات الرسايل المحسوبة لكارت بنك الأهلي:
 * جدول (التاريخ، النوع، المبلغ) مقسّم 20 صف في الصفحة مع الإجمالي المحسوب،
 * وحالات التحميل والخطأ والفراغ.
 */
@Composable
fun BankAhliOpsSection(
    cardId: String,
    viewModel: BankAhliViewModel = hiltViewModel(),
) {
    val opsByCard by viewModel.opsByCard.collectAsStateWithLifecycle()
    val totalsByCard by viewModel.totalsByCard.collectAsStateWithLifecycle()
    val loading by viewModel.opsLoading.collectAsStateWithLifecycle()
    val error by viewModel.opsError.collectAsStateWithLifecycle()
    var page by remember(cardId) { mutableStateOf(0) }

    LaunchedEffect(cardId) { viewModel.refresh() }

    val ops = opsByCard[cardId].orEmpty()
    val total = totalsByCard[cardId]
    val pageCount = if (ops.isEmpty()) 1 else (ops.size + PAGE_SIZE - 1) / PAGE_SIZE
    val safePage = page.coerceIn(0, pageCount - 1)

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
                else -> {
                    Text(
                        "عدد العمليات: ${ops.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    val start = safePage * PAGE_SIZE
                    val pageOps = ops.drop(start).take(PAGE_SIZE)
                    OpsTableHead()
                    for (op in pageOps) {
                        OpsTableRow(
                            OpTableRow(
                                sender = op.sender,
                                date = op.dateTime.ifBlank { "—" },
                                account = op.account,
                                type = typeLabel(op.type),
                                amount = signedAmount(op.amount),
                                error = op.error,
                            )
                        )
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
}
