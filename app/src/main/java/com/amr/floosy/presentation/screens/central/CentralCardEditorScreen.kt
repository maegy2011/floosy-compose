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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
    var newRuleKind by remember { mutableStateOf("خصم") }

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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newRuleText, onValueChange = { newRuleText = it }, label = { Text("نص القاعدة") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = newRuleKind, onValueChange = { newRuleKind = it }, label = { Text("نوع") }, modifier = Modifier.weight(0.5f))
            }
            Button(onClick = {
                val cid = cardId ?: selectedCard?.id
                if (!cid.isNullOrBlank() && newRuleText.isNotBlank()) {
                    viewModel.addRule(CentralRule(id = UUID.randomUUID().toString(), centralCardId = cid, text = newRuleText, kind = newRuleKind))
                    newRuleText = ""
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("إضافة قاعدة") }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules, key = { it.id }) { rule ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${rule.text} (${rule.kind})", modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteRule(rule.id) }) {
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
}
