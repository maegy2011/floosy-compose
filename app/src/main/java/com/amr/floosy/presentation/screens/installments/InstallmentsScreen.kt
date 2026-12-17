package com.amr.floosy.presentation.screens.installments

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.presentation.viewmodel.InstallmentViewModel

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

    LaunchedEffect(cardId) {
        if (!cardId.isNullOrBlank()) viewModel.selectCard(cardId)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("التقسيط", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAdd(cardId.orEmpty()) }) {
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
                items(plans, key = { it.id }) { plan ->
                    InstallmentPlanCard(
                        plan = plan,
                        onEdit = { onEdit(plan) },
                        onDelete = { viewModel.deleteById(plan.id) },
                        onPost = { viewModel.postInstallment(plan) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallmentPlanCard(
    plan: InstallmentPlan,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPost: () -> Unit
) {
    val progress = if (plan.count > 0) plan.posted.toFloat() / plan.count.toFloat() else 0f
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "تعديل") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "حذف") }
            }
            Text("الحساب: ${plan.accountNo}", style = MaterialTheme.typography.bodySmall)
            Text("المبلغ: ${plan.amount}  ×  ${plan.count}", style = MaterialTheme.typography.bodyMedium)
            Text("النوع: ${plan.kind}  |  التسديد: ${plan.dueMode}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${plan.posted}/${plan.count} مسدد", style = MaterialTheme.typography.labelSmall)
                Text("تسديد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(0.dp))
            }
            AnimatedVisibility(visible = plan.posted < plan.count) {
                // placeholder for post action
            }
        }
    }
}
