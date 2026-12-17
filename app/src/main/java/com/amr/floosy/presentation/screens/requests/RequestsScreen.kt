package com.amr.floosy.presentation.screens.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.presentation.viewmodel.BalanceAlertViewModel
import com.amr.floosy.presentation.viewmodel.RequestAlert
import com.amr.floosy.presentation.viewmodel.RequestViewModel
import com.amr.floosy.presentation.viewmodel.SchedViewModel
import java.util.Locale

/** شاشة الريكوست: التنبيهات المستحقة + البحث + الرسائل المطابقة للقوالب. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: RequestViewModel = hiltViewModel(),
    schedViewModel: SchedViewModel = hiltViewModel(),
    balanceViewModel: BalanceAlertViewModel = hiltViewModel(),
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val min by viewModel.min.collectAsStateWithLifecycle()
    val centralBalance by viewModel.centralBalance.collectAsStateWithLifecycle()
    val dueItems by schedViewModel.dueItems.collectAsStateWithLifecycle()
    val balanceAlerts by balanceViewModel.alerts.collectAsStateWithLifecycle()
    val pageColor = rememberPageColor("request")
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    // التثبيت (نظير RequestStore.setPinned): يفضل محفوظ في SharedPreferences
    var pins by remember { mutableStateOf(loadPins(context)) }
    var confirmDueKey by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<RequestAlert?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        // الشارة تُصفَّر عند فتح الصفحة فقط (نظير RequestStore.setSeen/setBadge في RequestActivity)
        viewModel.setSeen()
    }
    // إعادة قراءة التثبيت بعد التحديث (بعد تنقية المثبتات الأقدم من 30 يومًا)
    LaunchedEffect(alerts) { pins = loadPins(context) }

    val filtered = remember(alerts, query, pins) {
        val q = query.trim().lowercase(Locale.US)
        val base = if (q.isEmpty()) alerts else alerts.filter { it.body.lowercase(Locale.US).contains(q) }
        // المثبت أولاً ثم الأحدث (القائمة أصلًا مرتبة تنازليًا بالطابع)
        base.sortedBy { if (it.key in pins) 0 else 1 }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الريكوست", fontWeight = FontWeight.Bold) },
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
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "تحديث")
                    }
                    TextButton(onClick = onOpenSettings) { Text("إعدادات") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ─── التنبيهات المستحقة ───
            if (dueItems.isNotEmpty()) {
                item(key = "due_header") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Request table — التنبيهات المستحقة (${dueItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            for (due in dueItems) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            due.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            due.period + " — " + lateLabel(due.stamp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(onClick = { confirmDueKey = due.key }) {
                                        Text("تم")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ─── كارت تنبيه الأرصدة (نظير BalanceAlertsView.make) ───
            if (balanceAlerts.isNotEmpty()) {
                item(key = "balance_alerts") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "تنبيه الأرصدة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(8.dp))
                            for (a in balanceAlerts) {
                                val bank = a.bank.ifBlank { "—" }
                                val acc = if (a.account.isBlank()) "" else " · ${a.account}"
                                Text(
                                    "البنك: $bank$acc",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "حد الرصيد عند: " + String.format(Locale.US, "%,.2f", a.amount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            // ─── ملخص حد الرصيد ───
            min?.let { m ->
                item(key = "min_summary") {
                    val now = System.currentTimeMillis()
                    val snoozed = m.snoozedUntil > now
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
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (m.threshold <= 0.0) "غير مفعّل"
                                else String.format(Locale.US, "%,.2f", m.threshold),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                "الرصيد الحالي: " + String.format(Locale.US, "%,.2f", centralBalance),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (RequestEngine.shouldShow(
                                    m.threshold, centralBalance, m.dismissed,
                                    m.hasDismissed, m.snoozedUntil, now
                                )
                            ) {
                                Text(
                                    "الرصيد تحت الحد الأدنى",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (snoozed) {
                                Text(
                                    "مؤجل حتى " + java.text.SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm", Locale.US
                                    ).format(java.util.Date(m.snoozedUntil)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // ─── البحث ───
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("ابحث في الرسايل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (loading) {
                item(key = "loading") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            error?.let { msg ->
                item(key = "error") {
                    Text(
                        msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (!loading && alerts.isEmpty()) {
                item(key = "empty") {
                    Text(
                        if (templates.isEmpty()) "لا توجد قوالب — ضيف فورمة من إعدادات الريكوست"
                        else "لا توجد رسايل مطابقة",
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (!loading && filtered.isEmpty()) {
                item(key = "empty_search") {
                    Text(
                        "🔍 مفيش نتيجة للبحث — جرب كلمة تانية",
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(filtered, key = { it.key }) { alert ->
                val pinned = alert.key in pins
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                alert.dateTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = {
                                pins = togglePin(context, alert.key, pins)
                            }) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = if (pinned) "إلغاء تثبيت الرسالة" else "تثبيت الرسالة",
                                    tint = if (pinned) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { confirmDelete = alert }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "حذف الرسالة",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        Text(
                            alert.body,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (pinned) "مثبتة" else "رسالة مطابقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pinned) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    confirmDueKey?.let { key ->
        AlertDialog(
            onDismissRequest = { confirmDueKey = null },
            title = { Text("تعليم التنبيه كمنفذ؟") },
            text = { Text("هيتسجل إن التنبيه ده اتنفذ ومش هيظهر تاني.") },
            confirmButton = {
                TextButton(onClick = {
                    schedViewModel.dismissDue(key)
                    confirmDueKey = null
                }) { Text("تم") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDueKey = null }) { Text("لأ") }
            },
        )
    }

    confirmDelete?.let { alert ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("حذف الرسالة") },
            text = { Text("تمسح الرسالة دي وتتجاهلها؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.ignoreAlert(alert.key)
                    confirmDelete = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("لأ") }
            },
        )
    }
}

private fun loadPins(context: android.content.Context): Set<String> =
    context.getSharedPreferences("req_pin", android.content.Context.MODE_PRIVATE)
        .getStringSet("s", emptySet())?.toSet() ?: emptySet()

private fun togglePin(
    context: android.content.Context,
    key: String,
    current: Set<String>,
): Set<String> {
    val next = if (key in current) current - key else current + key
    context.getSharedPreferences("req_pin", android.content.Context.MODE_PRIVATE)
        .edit().putStringSet("s", next).apply()
    return next
}

private fun lateLabel(stamp: Long): String {
    val diff = System.currentTimeMillis() - stamp
    if (diff <= 0L) return "قادم"
    val days = diff / (24L * 3600 * 1000)
    return if (days >= 1) "متأخر $days يوم" else "اليوم"
}
