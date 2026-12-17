package com.amr.floosy.presentation.screens.central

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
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
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.presentation.viewmodel.CentralViewModel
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
    val balance by viewModel.balance.collectAsStateWithLifecycle()

    var showAddCard by remember { mutableStateOf(false) }
    var showAddRule by remember { mutableStateOf(false) }
    var showAddManual by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("المركزي", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddCard = true }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة كارت")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("الكروت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(cards, key = { it.id }) { card ->
                Card(
                    onClick = { viewModel.selectCard(card.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (card.id == selectedId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onEditCard(card.id) }) { Icon(Icons.Filled.Edit, contentDescription = "تعديل") }
                        IconButton(onClick = { viewModel.deleteCard(card.id) }) { Icon(Icons.Filled.Delete, contentDescription = "حذف") }
                    }
                }
            }

            if (selectedId != null) {
                item { Spacer(Modifier.height(8.dp)) }
                item {
                    Text("القواعد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                items(rules, key = { it.id }) { rule ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${rule.text} (${rule.kind})", modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteRule(rule.id) }) { Icon(Icons.Filled.Delete, contentDescription = "حذف") }
                        }
                    }
                }
                item {
                    TextButton(onClick = { showAddRule = true }) { Text("+ إضافة قاعدة") }
                }

                item { Spacer(Modifier.height(8.dp)) }
                item {
                    Text("الحركات اليدوية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                items(manuals, key = { it.id }) { m ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.amount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${m.purpose}  ${m.dateTime}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { viewModel.deleteManual(m.id) }) { Icon(Icons.Filled.Delete, contentDescription = "حذف") }
                        }
                    }
                }
                item {
                    TextButton(onClick = { showAddManual = true }) { Text("+ إضافة حركة") }
                }

                item { Spacer(Modifier.height(8.dp)) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("الرصيد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("$balance", style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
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
    if (showAddRule && selectedId != null) {
        RuleDialog(
            onDismiss = { showAddRule = false },
            onConfirm = { text, kind ->
                viewModel.addRule(CentralRule(id = UUID.randomUUID().toString(), centralCardId = selectedId!!, text = text, kind = kind))
                showAddRule = false
            }
        )
    }
    if (showAddManual && selectedId != null) {
        ManualDialog(
            onDismiss = { showAddManual = false },
            onConfirm = { amount, purpose, dateTime ->
                viewModel.addManual(CentralManual(centralCardId = selectedId!!, amount = amount, purpose = purpose, dateTime = dateTime))
                showAddManual = false
            }
        )
    }
}

// helper to avoid typo

@Composable
private fun SimpleInputDialog(title: String, label: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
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
private fun RuleDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("خصم") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قاعدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("النص") })
                OutlinedTextField(value = kind, onValueChange = { kind = it }, label = { Text("النوع") })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(text, kind) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ManualDialog(onDismiss: () -> Unit, onConfirm: (Double, String, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حركة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") })
                OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("الغرض") })
                OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text("التاريخ") })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(amount.toDoubleOrNull() ?: 0.0, purpose, dateTime) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
