package com.amr.floosy.presentation.screens.central

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.presentation.viewmodel.CentralViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CentralCardEditorScreen(
    cardId: String? = null,
    onBack: () -> Unit = {},
    viewModel: CentralViewModel = hiltViewModel()
) {
    LaunchedEffect(cardId) {
        if (!cardId.isNullOrBlank()) viewModel.selectCard(cardId)
    }
    val selectedCard by viewModel.selectedCard.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()

    var name by remember(selectedCard) { mutableStateOf(selectedCard?.name ?: "") }
    var newRuleText by remember { mutableStateOf("") }
    var newRuleKind by remember { mutableStateOf(CentralEngine.KIND_DEDUCT) }
    var pendingRuleDelete by remember { mutableStateOf<CentralRule?>(null) }
    var editingRule by remember { mutableStateOf<CentralRule?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(if (cardId == null) "إضافة كارت مركزي" else "تعديل كارت مركزي") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الكارت") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val id = cardId ?: UUID.randomUUID().toString()
                if (cardId == null) viewModel.addCard(CentralCard(id = id, name = name)) else viewModel.updateCard(CentralCard(id = id, name = name))
                viewModel.selectCard(id)
            }, modifier = Modifier.fillMaxWidth()) { Text("حفظ الاسم") }

            Spacer(Modifier.height(8.dp))
            Text("القواعد", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newRuleText, onValueChange = { newRuleText = it }, label = { Text("نص القاعدة") }, modifier = Modifier.weight(1f))
                FilterChip(
                    selected = newRuleKind == CentralEngine.KIND_DEDUCT,
                    onClick = { newRuleKind = CentralEngine.KIND_DEDUCT },
                    label = { Text("خصم") },
                    modifier = Modifier.padding(start = 8.dp)
                )
                FilterChip(
                    selected = newRuleKind == CentralEngine.KIND_ADD,
                    onClick = { newRuleKind = CentralEngine.KIND_ADD },
                    label = { Text("اضافة") },
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Button(onClick = {
                val cid = cardId ?: selectedCard?.id
                if (cid != null && cid.isNotBlank() && newRuleText.isNotBlank()) {
                    viewModel.addRule(CentralRule(id = UUID.randomUUID().toString(), centralCardId = cid, text = newRuleText, kind = newRuleKind))
                    newRuleText = ""
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("إضافة قاعدة") }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules, key = { it.id }) { rule ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${rule.text} (${rule.kind})", modifier = Modifier.weight(1f))
                            IconButton(onClick = { editingRule = rule }) {
                                Icon(Icons.Filled.Edit, contentDescription = "تعديل")
                            }
                            IconButton(onClick = { pendingRuleDelete = rule }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("رجوع") }
        }
    }

    // تأكيد حذف القاعدة (نظير «تمسح الرسالة دي؟» في RulesCardUi)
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
            },
        )
    }

    // تعديل نص/نوع قاعدة (نظير RulesCardEdit.pop)
    editingRule?.let { rule ->
        var text by remember(rule.id) { mutableStateOf(rule.text) }
        var kind by remember(rule.id) {
            mutableStateOf(
                if (rule.kind.trim() == "إضافة" || rule.kind.trim() == CentralEngine.KIND_ADD) {
                    CentralEngine.KIND_ADD
                } else {
                    CentralEngine.KIND_DEDUCT
                }
            )
        }
        AlertDialog(
            onDismissRequest = { editingRule = null },
            title = { Text("تعديل القاعدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص القاعدة") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = kind == CentralEngine.KIND_DEDUCT,
                            onClick = { kind = CentralEngine.KIND_DEDUCT },
                            label = { Text("خصم") }
                        )
                        FilterChip(
                            selected = kind == CentralEngine.KIND_ADD,
                            onClick = { kind = CentralEngine.KIND_ADD },
                            label = { Text("اضافة") },
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) {
                        viewModel.updateRule(rule.id, text, kind)
                    }
                    editingRule = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingRule = null }) { Text("إلغاء") }
            },
        )
    }
}
