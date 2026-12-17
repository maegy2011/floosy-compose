package com.amr.floosy.presentation.screens.installments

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.presentation.viewmodel.InstallmentViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsScreen(
    onBack: () -> Unit,
    cardId: String? = null,
    onAdd: (String) -> Unit = {},
    onEdit: (InstallmentPlan) -> Unit = {},
    viewModel: InstallmentViewModel = hiltViewModel()
) {
    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val salaryDates by viewModel.salaryDates.collectAsStateWithLifecycle()
    val gapMessage by viewModel.salaryGapsMessage.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()

    var editorCardId by remember { mutableStateOf<String?>(null) }
    var editorPlanId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<InstallmentPlan?>(null) }

    LaunchedEffect(cardId) {
        if (!cardId.isNullOrBlank()) viewModel.selectCard(cardId)
    }

    // فتح شاشة المحرر داخليًا (Navigation لا يوصلها حاليًا)
    val activeCard = cardId?.takeIf { it.isNotBlank() } ?: editorCardId
    if (editorCardId != null) {
        InstallmentEditorScreen(
            cardId = activeCard.orEmpty(),
            planId = editorPlanId,
            onBack = {
                editorCardId = null
                editorPlanId = null
            },
            viewModel = viewModel
        )
        return
    }

    val sorted = remember(plans) { InstallmentEngine.sortedByFirstDate(plans) }
    val totalRemaining = remember(plans) { plans.sumOf { InstallmentEngine.remaining(it) } }
    val totalPosted = remember(plans) { plans.sumOf { it.posted.coerceAtMost(it.count.coerceAtLeast(0)) } }
    val totalCount = remember(plans) { plans.sumOf { it.count.coerceAtLeast(0) } }
    val nextPlan = remember(plans, salaryDates) {
        plans.filter { it.posted < it.count }
            .map { it to InstallmentEngine.nextDue(it, salaryDates) }
            .filter { it.second > 0L }
            .minByOrNull { it.second }
    }
    val now = System.currentTimeMillis()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("التقسيط", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                val targetCard = cardId?.takeIf { it.isNotBlank() }
                    ?: cards.firstOrNull()?.id.orEmpty()
                onAdd(targetCard)
                editorPlanId = null
                editorCardId = targetCard
            }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة")
            }
        }
    ) { padding ->
        if (plans.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) { Text("لا توجد خطط تقسيط") }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SummaryCard(
                        totalRemaining = totalRemaining,
                        totalPosted = totalPosted,
                        totalCount = totalCount,
                        nextPlan = nextPlan
                    )
                }
                if (gapMessage.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                text = gapMessage,
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                items(sorted, key = { it.id }) { plan ->
                    InstallmentPlanCard(
                        plan = plan,
                        salaryDates = salaryDates,
                        now = now,
                        onEdit = {
                            onEdit(plan)
                            editorPlanId = plan.id
                            editorCardId = plan.cardId.ifBlank {
                                cardId?.takeIf { it.isNotBlank() }
                                    ?: cards.firstOrNull()?.id.orEmpty()
                            }
                        },
                        onDelete = { pendingDelete = plan },
                        onPost = { viewModel.postInstallment(plan) }
                    )
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف بند القسط") },
            text = {
                Text(
                    "تمسح بند القسط \"${toDelete.name.ifBlank { "قسط" }}\"؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteById(toDelete.id)
                    pendingDelete = null
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("لأ") }
            }
        )
    }
}

@Composable
private fun SummaryCard(
    totalRemaining: Double,
    totalPosted: Int,
    totalCount: Int,
    nextPlan: Pair<InstallmentPlan, Long>?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إجمالي المتبقي", style = MaterialTheme.typography.labelMedium)
                    Text(
                        formatMoney(totalRemaining),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("المسدد", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "$totalPosted / $totalCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (totalCount > 0) {
                LinearProgressIndicator(
                    progress = { totalPosted.toFloat() / totalCount.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val next = nextPlan
            if (next != null) {
                Text(
                    "القسط القادم: ${next.first.name.ifBlank { "قسط" }} — ${InstallmentEngine.dayStr(next.second)}",
                    style = MaterialTheme.typography.bodySmall
                )
            } else if (totalCount > 0 && totalPosted >= totalCount) {
                Text("كل الأقساط مسددة", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun InstallmentPlanCard(
    plan: InstallmentPlan,
    salaryDates: List<String>,
    now: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPost: () -> Unit
) {
    val done = plan.count > 0 && plan.posted >= plan.count
    val next = if (done) 0L else InstallmentEngine.nextDue(plan, salaryDates)
    val overdue = !done && next > 0L && next <= now
    val remaining = InstallmentEngine.remaining(plan)
    val progress = if (plan.count > 0) {
        plan.posted.coerceIn(0, plan.count).toFloat() / plan.count.toFloat()
    } else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    plan.name.ifBlank { "قسط" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatMoney(remaining),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        done -> MaterialTheme.colorScheme.primary
                        overdue -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (plan.accountNo.isNotBlank()) {
                Text("الحساب: ${plan.accountNo}", style = MaterialTheme.typography.bodySmall)
            }
            val dueText = when {
                done -> "مكتمل"
                next <= 0L -> "بدون تاريخ استحقاق"
                else -> "الاستحقاق: ${InstallmentEngine.dayStr(next)}"
            }
            val meta = buildString {
                append(plan.posted)
                append(" / ")
                append(plan.count)
                if (InstallmentEngine.isDeclining(plan)) append(" · متناقص")
                if (InstallmentEngine.isSalaryMode(plan)) append(" · مرتب")
            }
            Text(
                "$dueText · $meta",
                style = MaterialTheme.typography.bodySmall,
                color = if (overdue) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (!done) {
                    Button(onClick = onPost) { Text("تسديد") }
                    Spacer(Modifier.weight(1f))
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
}

private fun formatMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)
