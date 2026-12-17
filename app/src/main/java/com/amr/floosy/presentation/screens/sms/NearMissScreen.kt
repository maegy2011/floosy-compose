package com.amr.floosy.presentation.screens.sms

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.presentation.viewmodel.NearMissViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** شاشة مراجعة الرسائل القريبة من القوالب: عرض + حذف + مسح الكل. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearMissScreen(
    onBack: () -> Unit,
    viewModel: NearMissViewModel = hiltViewModel(),
) {
    val nearMisses by viewModel.nearMisses.collectAsStateWithLifecycle()
    val rulesById by viewModel.rulesById.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Pair<NearMiss, SmsRule>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (nearMisses.isEmpty()) "رسائل محتاجة مراجعة"
                        else "🔴 رسائل محتاجة مراجعة (${nearMisses.size})",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (nearMisses.isNotEmpty()) {
                        TextButton(onClick = { confirmClear = true }) { Text("مسح الكل") }
                    }
                },
            )
        },
    ) { padding ->
        if (nearMisses.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("لا توجد رسائل محتاجة مراجعة", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(nearMisses, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.body.ifBlank { "—" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "النطاق: ${item.scope.ifBlank { "—" }} · القاعدة: ${item.ruleId.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (item.stamp > 0L) formatNearMissStamp(item.stamp) else "—",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                // نص القاعدة المرتبطة (نظير ReviewUi.row: «كانت هتمسك: ...»)
                                val linked = rulesById[item.ruleId]?.let { r ->
                                    if (item.scope.isBlank() || r.cardId == item.scope) r else null
                                } ?: rulesById[item.ruleId]
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (linked != null) "كانت هتمسك: ${linked.text}"
                                    else "كانت هتمسك: — (القاعدة المرتبطة مش موجودة)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (linked != null) {
                                    TextButton(onClick = { editTarget = item to linked }) {
                                        Text("تعديل القاعدة")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(onClick = { viewModel.accept(item) }) {
                                        Text("قبول كقاعدة")
                                    }
                                    TextButton(onClick = { viewModel.ignore(item) }) {
                                        Text("تجاهل")
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.delete(item.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ─── تعديل القاعدة المرتبطة (نظير RulesCardEdit.pop) ───
    editTarget?.let { (item, rule) ->
        var eText by remember(rule.id) { mutableStateOf(rule.text) }
        var eKind by remember(rule.id) { mutableStateOf(rule.kind.ifBlank { "خصم" }) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("تعديل القاعدة") },
            text = {
                Column {
                    OutlinedTextField(
                        value = eText,
                        onValueChange = { eText = it },
                        label = { Text("نص الرسالة أو القالب (# بين الأجزاء)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(
                            selected = eKind == "خصم",
                            onClick = { eKind = "خصم" },
                        )
                        Text("خصم")
                        RadioButton(
                            selected = eKind == "إضافة",
                            onClick = { eKind = "إضافة" },
                        )
                        Text("إضافة")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = eText.isNotBlank(),
                    onClick = {
                        if (eText.isNotBlank()) {
                            viewModel.updateRule(
                                rule.copy(text = eText.trim(), kind = eKind),
                                removeNearMissId = item.id,
                            )
                            editTarget = null
                        }
                    },
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) { Text("إلغاء") }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("مسح الكل") },
            text = { Text("مسح كل الرسائل المحتاجة مراجعة؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAll()
                        confirmClear = false
                    }
                ) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء") }
            },
        )
    }
}

private fun formatNearMissStamp(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))
