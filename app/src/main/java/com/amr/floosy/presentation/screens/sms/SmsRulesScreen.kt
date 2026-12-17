package com.amr.floosy.presentation.screens.sms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.presentation.viewmodel.RuleCounts
import com.amr.floosy.presentation.viewmodel.SmsRulesViewModel

/** شاشة قواعد رسايل بطاقة: عرض + إضافة (خصم/إضافة) + حذف. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsRulesScreen(
    cardId: String,
    onBack: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
    viewModel: SmsRulesViewModel = hiltViewModel(),
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val counts by viewModel.ruleCounts.collectAsStateWithLifecycle()
    val pendingNearMiss by viewModel.pendingNearMiss.collectAsStateWithLifecycle()
    val messageList by viewModel.messageList.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    var editRule by remember { mutableStateOf<SmsRule?>(null) }

    LaunchedEffect(cardId) {
        viewModel.selectCard(cardId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("قواعد الرسائل", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.resetPreview()
                showAdd = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة قاعدة")
            }
        },
    ) { padding ->
        if (rules.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("لا توجد قواعد رسائل", style = MaterialTheme.typography.bodyLarge)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // صف الرسائل المحتاجة مراجعة لنطاق البطاقة (نظير RulesCardUi.fillList)
            if (pendingNearMiss > 0) {
                item(key = "pending_review") {
                    OutlinedButton(
                        onClick = { onNavigate("near_miss") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("رسايل محتاجة مراجعة ($pendingNearMiss)")
                    }
                }
            }
            items(rules, key = { it.id }) { rule ->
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
                                rule.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "النوع: ${rule.kind}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            val cnt = counts[rule.id] ?: RuleCounts()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { viewModel.openPreview(rule, true) },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                ) { Text("مطابق ${cnt.matched}") }
                                TextButton(
                                    onClick = { viewModel.openPreview(rule, false) },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                ) { Text("غير مطابق ${cnt.near}") }
                            }
                        }
                        IconButton(onClick = { confirmDeleteId = rule.id }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "حذف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = { editRule = rule }) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "تعديل القاعدة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var text by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("خصم") }
        LaunchedEffect(text) { viewModel.preview(text) }
        AlertDialog(
            onDismissRequest = {
                showAdd = false
                viewModel.resetPreview()
            },
            title = { Text("إضافة قاعدة رسالة") },
            text = {
                Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص الرسالة أو القالب (# بين الأجزاء)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (text.isBlank()) "اكتب نص الرسالة لمعاينة المطابقة"
                            else "${preview.matched} رسالة مطابقة" +
                                (if (preview.near > 0) " · ${preview.near} قريبة غير مطابقة" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (text.isNotBlank() && preview.matched == 0)
                                MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (text.isNotBlank()) {
                            TextButton(onClick = { text = viewModel.autoTemplate(text) }) {
                                Text("قالب تلقائي")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (text.isNotBlank() && preview.text == text.trim() &&
                        (preview.matched > 0 || preview.near > 0)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (preview.matched > 0) {
                                TextButton(onClick = { viewModel.openPreviewText(text, true) }) {
                                    Text("عرض المطابق (${preview.matched})")
                                }
                            }
                            if (preview.near > 0) {
                                TextButton(onClick = { viewModel.openPreviewText(text, false) }) {
                                    Text("عرض القريبة (${preview.near})")
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = kind == "خصم",
                                onClick = { kind = "خصم" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = kind == "خصم", onClick = null)
                            Text("خصم")
                        }
                        Spacer(Modifier.height(0.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = kind == "إضافة",
                                onClick = { kind = "إضافة" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = kind == "إضافة", onClick = null)
                            Text("إضافة")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank() && preview.text == text.trim(),
                    onClick = {
                        if (text.isNotBlank() && preview.text == text.trim()) {
                            viewModel.add(text, kind)
                            showAdd = false
                            viewModel.resetPreview()
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdd = false
                    viewModel.resetPreview()
                }) { Text("إلغاء") }
            },
        )
    }

    // ─── تعديل قاعدة (نظير RulesCardEdit.pop): معاينة إلزامية قبل الحفظ ───
    editRule?.let { rule ->
        var eText by remember(rule.id) { mutableStateOf(rule.text) }
        var eKind by remember(rule.id) { mutableStateOf(rule.kind.ifBlank { "خصم" }) }
        var ePreviewText by remember(rule.id) { mutableStateOf<String?>(null) }
        LaunchedEffect(eText) { viewModel.preview(eText) }
        LaunchedEffect(preview.text) {
            if (preview.text == eText.trim() && eText.isNotBlank()) ePreviewText = eText.trim()
        }
        AlertDialog(
            onDismissRequest = {
                editRule = null
                viewModel.resetPreview()
            },
            title = { Text("تعديل الرسالة") },
            text = {
                Column {
                    OutlinedTextField(
                        value = eText,
                        onValueChange = { eText = it },
                        label = { Text("نص الرسالة أو القالب (# بين الأجزاء)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (eText.isBlank()) "اكتب نص الرسالة لمعاينة المطابقة"
                        else if (ePreviewText != eText.trim()) "جاري المعاينة..."
                        else "${preview.matched} رسالة مطابقة" +
                            (if (preview.near > 0) " · ${preview.near} قريبة غير مطابقة" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (eText.isNotBlank() && ePreviewText == eText.trim() && preview.matched == 0)
                            MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (eText.isNotBlank() && ePreviewText == eText.trim() &&
                        (preview.matched > 0 || preview.near > 0)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (preview.matched > 0) {
                                TextButton(onClick = { viewModel.openPreviewText(eText, true) }) {
                                    Text("عرض المطابق (${preview.matched})")
                                }
                            }
                            if (preview.near > 0) {
                                TextButton(onClick = { viewModel.openPreviewText(eText, false) }) {
                                    Text("عرض القريبة (${preview.near})")
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = eKind == "خصم",
                                onClick = { eKind = "خصم" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = eKind == "خصم", onClick = null)
                            Text("خصم")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = eKind == "إضافة",
                                onClick = { eKind = "إضافة" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = eKind == "إضافة", onClick = null)
                            Text("إضافة")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = eText.isNotBlank() && ePreviewText == eText.trim(),
                    onClick = {
                        if (eText.isNotBlank() && ePreviewText == eText.trim()) {
                            viewModel.update(rule.copy(text = eText.trim(), kind = eKind))
                            editRule = null
                            viewModel.resetPreview()
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    editRule = null
                    viewModel.resetPreview()
                }) { Text("إلغاء") }
            },
        )
    }

    // ─── قائمة معاينة الرسائل (نظير RulePreviewUi.show) ───
    messageList?.let { list ->
        AlertDialog(
            onDismissRequest = { viewModel.closePreview() },
            title = {
                Text(
                    (if (list.matched) "رسائل مطابقة" else "رسائل قريبة غير مطابقة") +
                        " (${list.items.size})"
                )
            },
            text = {
                if (list.items.isEmpty()) {
                    Text("مفيش رسايل في المدى المحدد")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(list.items) { m ->
                            Column {
                                Text(
                                    "${m.addr} — ${m.dateTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    m.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closePreview() }) { Text("قفل") }
            },
        )
    }

    // ─── تأكيد مسح القاعدة ───
    confirmDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text("حذف القاعدة") },
            text = { Text("تمسح الرسالة دي؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(id)
                    confirmDeleteId = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text("لأ") }
            },
        )
    }
}
