package com.amr.floosy.presentation.screens.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.data.sms.SmsPerm
import com.amr.floosy.data.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences
) : ViewModel() {

    val darkTheme: StateFlow<Boolean> = appPreferences.darkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val themeMode: StateFlow<ThemeMode> = appPreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.AUTO)

    val pageColors: StateFlow<String> = appPreferences.pageColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { runCatching { appPreferences.setThemeMode(mode) } }
    }

    fun setDarkTheme(value: Boolean) {
        viewModelScope.launch { runCatching { appPreferences.setDarkTheme(value) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val pageColors by viewModel.pageColors.collectAsStateWithLifecycle()
    val pageColor = rememberPageColor("settings")

    val context = LocalContext.current
    var missingPerms by remember {
        mutableStateOf(SmsPerm.missingSmsPermissions(context))
    }
    val receiveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        missingPerms = SmsPerm.missingSmsPermissions(context)
    }
    val readLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        missingPerms = SmsPerm.missingSmsPermissions(context)
        // بعد قراءة الرسايل نطلب استقبال الرسايل لو لسه ناقص (نظير SmsPerm.ensure القديم).
        if (Manifest.permission.RECEIVE_SMS in missingPerms) {
            receiveLauncher.launch(Manifest.permission.RECEIVE_SMS)
        }
    }
    // تحديث الحالة عند العودة للشاشة (لو الإذن اتغيّر من إعدادات النظام)
    LaunchedEffect(Unit) {
        missingPerms = SmsPerm.missingSmsPermissions(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع")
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
            // ─── المظهر ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "وضع العرض",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تلقائي مع النظام أو نهاري أو ليلي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    ThemeMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                            )
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    AnimatedVisibility(visible = themeMode != ThemeMode.AUTO) {
                        Text(
                            if (darkTheme) "الوضع الليلي مفعّل" else "الوضع النهاري مفعّل",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ─── سنترال بنك ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "سنترال بنك",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "كشف التحويلات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("central") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("سنترال بنك — كشف التحويلات") }
                }
            }

            // ─── النسخ الاحتياطي ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "النسخ الاحتياطي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تصدير واستيراد كل بيانات التطبيق",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onNavigate("backup") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("النسخ الاحتياطي")
                    }
                }
            }

            // ─── ألوان الصفحات ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "ألوان الصفحات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (pageColors.isBlank()) "الافتراضي" else pageColors,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("page_colors") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ألوان الصفحات")
                    }
                }
            }

            // ─── أدوات الرسائل والتنبيهات ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "الرسائل والتنبيهات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("sms_classify") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("تصنيف الرسائل حسب المرسل") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("near_miss") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("رسائل قريبة من القالب") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("sms_ignore") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("الرسائل المتجاهلة") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate("balance_alerts") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("تنبيهات الأرصدة") }
                }
            }

            // ─── إذن الرسائل ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "قراءة الرسائل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "حالة الإذن: " + if (missingPerms.isEmpty()) "ممنوح" else "غير ممنوح",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "قراءة الرسائل: " +
                            if (SmsPerm.hasSmsPermission(context)) "ممنوح" else "غير ممنوح",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "استقبال الرسائل: " +
                            if (SmsPerm.hasReceiveSmsPermission(context)) "ممنوح" else "غير ممنوح",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            when {
                                Manifest.permission.READ_SMS in missingPerms ->
                                    readLauncher.launch(Manifest.permission.READ_SMS)
                                Manifest.permission.RECEIVE_SMS in missingPerms ->
                                    receiveLauncher.launch(Manifest.permission.RECEIVE_SMS)
                            }
                        },
                        enabled = missingPerms.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (missingPerms.isEmpty()) "الإذن ممنوح"
                            else if (Manifest.permission.READ_SMS in missingPerms)
                                "منح إذن قراءة الرسائل"
                            else "منح إذن استقبال الرسائل"
                        )
                    }
                }
            }

            // ─── حول التطبيق ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "حول التطبيق",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("فلوسي فين 2.0.0", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "تطبيق إدارة الأموال",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
