package com.amr.floosy.presentation.screens.requests

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.data.notification.FloosyNotifications
import com.amr.floosy.domain.model.SchedItem
import com.amr.floosy.presentation.viewmodel.RequestViewModel
import com.amr.floosy.presentation.viewmodel.SchedViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** إعدادات الريكوست: حد الرصيد + القوالب + الإشعارات المجدولة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestSettingsScreen(
    onBack: () -> Unit,
    viewModel: RequestViewModel = hiltViewModel(),
    schedViewModel: SchedViewModel = hiltViewModel(),
) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val min by viewModel.min.collectAsStateWithLifecycle()
    val schedItems by schedViewModel.items.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pageColor = rememberPageColor("request")

    LaunchedEffect(Unit) {
        runCatching { FloosyNotifications.ensureChannels(context) }
    }

    var thresholdText by remember(min) { mutableStateOf(min?.threshold?.toString() ?: "") }
    var dismissedText by remember(min) { mutableStateOf(min?.dismissed?.toString() ?: "") }
    var hasDismissed by remember(min) { mutableStateOf(min?.hasDismissed ?: false) }

    var showAddTemplate by remember { mutableStateOf(false) }
    var newTemplate by remember { mutableStateOf("") }

    var schedDialog by remember { mutableStateOf(false) }
    var editingSched by remember { mutableStateOf<SchedItem?>(null) }
    var schedText by remember { mutableStateOf("") }
    var schedMode by remember { mutableStateOf(0) }
    var schedDt by remember { mutableStateOf("") }
    var schedRepeat by remember { mutableStateOf(false) }

    val openSchedDialog: (SchedItem?) -> Unit = { item ->
        editingSched = item
        schedText = item?.text ?: ""
        schedMode = item?.mode ?: 0
        schedDt = item?.dt ?: ""
        schedRepeat = item?.repeat ?: false
        schedDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات الريكوست", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ─── حد الرصيد ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "الحد الأدنى للرصيد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it },
                        label = { Text("الحد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            thresholdText.toDoubleOrNull()?.let { viewModel.setThreshold(it) }
                        }) { Text("حفظ الحد") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { viewModel.snooze(24) }) {
                            Text("تأجيل 24 ساعة")
                        }
                    }
                    val now = System.currentTimeMillis()
                    val snoozed = (min?.snoozedUntil ?: 0L) > now
                    if (snoozed) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "مؤجل حتى " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                                    .format(Date(min?.snoozedUntil ?: now)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { viewModel.clearSnooze() }) { Text("إلغاء التأجيل") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("تفعيل حالة التجاهل")
                        Switch(checked = hasDismissed, onCheckedChange = { hasDismissed = it })
                    }
                    if (hasDismissed) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = dismissedText,
                            onValueChange = { dismissedText = it },
                            label = { Text("قيمة التجاهل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = {
                            dismissedText.toDoubleOrNull()?.let {
                                viewModel.setDismissed(it, hasDismissed)
                            }
                        }) { Text("حفظ التجاهل") }
                    }
                }
            }

            // ─── القوالب ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "القوالب (${templates.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (templates.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "لا توجد قوالب بعد — أضف قالبًا جديدًا",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    for (t in templates) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                t.text,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.deleteTemplate(t.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "مسح القالب",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            newTemplate = ""
                            showAddTemplate = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("إضافة قالب جديد")
                    }
                }
            }

            // ─── الإشعارات المجدولة ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "اشعارات مجدولة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { openSchedDialog(null) }) { Text("اضافة +") }
                    }
                    if (schedItems.isEmpty()) {
                        Text(
                            "لا توجد اشعارات مجدولة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    for (item in schedItems) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openSchedDialog(item) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val nm = item.text.trim().let {
                                    if (it.length > 30) it.substring(0, 30) else it
                                }
                                Text(nm, style = MaterialTheme.typography.bodyLarge)
                                val sub = when {
                                    item.mode == 0 -> "مع يوم الراتب"
                                    else -> item.dt.ifBlank { "بدون تاريخ" }
                                } + if (item.repeat) " · شهري" else ""
                                Text(
                                    sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = item.enabled,
                                onCheckedChange = { schedViewModel.toggle(item) },
                            )
                            IconButton(onClick = { schedViewModel.deleteById(item.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "مسح التنبيه",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ─── إضافة قالب ───
    if (showAddTemplate) {
        AlertDialog(
            onDismissRequest = {
                showAddTemplate = false
                newTemplate = ""
            },
            title = { Text("فورمة جديدة") },
            text = {
                OutlinedTextField(
                    value = newTemplate,
                    onValueChange = { newTemplate = it },
                    label = { Text("الصق فورمة الرسالة هنا") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val tx = newTemplate.trim()
                    if (tx.isNotEmpty()) {
                        viewModel.addTemplate(
                            com.amr.floosy.domain.model.RequestTemplate(text = tx)
                        )
                        newTemplate = ""
                        showAddTemplate = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddTemplate = false
                    newTemplate = ""
                }) { Text("إلغاء") }
            },
        )
    }

    // ─── إضافة/تعديل إشعار مجدول ───
    if (schedDialog) {
        AlertDialog(
            onDismissRequest = { schedDialog = false },
            title = { Text(if (editingSched == null) "إشعار مجدول جديد" else "تعديل الإشعار") },
            text = {
                Column {
                    OutlinedTextField(
                        value = schedText,
                        onValueChange = { schedText = it },
                        label = { Text("اكتب الاشعار الذي تريده") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = schedMode == 0, onClick = { schedMode = 0 })
                        Text("الظهور مع يوم الراتب")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = schedMode == 1, onClick = { schedMode = 1 })
                        Text("يوم محدد")
                    }
                    if (schedMode == 1) {
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = schedDt,
                            onValueChange = { schedDt = it },
                            label = { Text("التاريخ والساعة (yyyy-MM-dd HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = schedRepeat,
                            onCheckedChange = { schedRepeat = it },
                        )
                        Text("التكرار شهريا")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val tx = schedText.trim()
                    val ok = tx.isNotEmpty() && (schedMode != 1 || schedDt.isNotBlank())
                    if (ok) {
                        val edit = editingSched
                        if (edit == null) {
                            schedViewModel.addNew(tx, schedMode, schedDt.trim(), schedRepeat)
                        } else {
                            schedViewModel.update(
                                edit.copy(
                                    text = tx,
                                    mode = schedMode,
                                    dt = schedDt.trim(),
                                    repeat = schedRepeat
                                )
                            )
                        }
                        schedDialog = false
                    }
                }) { Text("تخزين") }
            },
            dismissButton = {
                TextButton(onClick = { schedDialog = false }) { Text("إلغاء") }
            },
        )
    }
}
