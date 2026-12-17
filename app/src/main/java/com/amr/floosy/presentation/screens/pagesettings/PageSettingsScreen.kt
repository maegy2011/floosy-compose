package com.amr.floosy.presentation.screens.pagesettings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.PageSettingsViewModel

/** اسم الصفحة: أسماء خاصة بالصفحات غير الملونة ثم الرجوع لمكتبة ألوان الصفحات. */
private fun pageTitle(key: String): String = when (key) {
    "bank_cards" -> "كروت البنوك"
    "bank_ahli" -> "بنك الأهلي"
    "visa_cards" -> "كروت الفيزا"
    "installments" -> "الأقساط"
    "salary" -> "المرتب"
    "requests" -> "الريكوست"
    "request_settings" -> "إعدادات الريكوست"
    "backup" -> "النسخ الاحتياطي"
    "page_colors" -> "ألوان الصفحات"
    "balance_alerts" -> "تنبيهات الرصيد"
    else -> if (key in PageColors.pages()) PageColors.label(key) else key
}

/** أزرار الاختصارات المتاحة لكل صفحة — كلها مسارات موجودة فعلًا في Navigation.kt. */
private fun shortcutsFor(pageKey: String, firstCardId: String?): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    when (pageKey) {
        "central" -> out.add("البنك المركزي" to "central")
        "request", "requests" -> {
            out.add("الريكوست" to "requests")
            out.add("إعدادات الريكوست" to "request_settings")
            out.add("تنبيهات الرصيد" to "balance_alerts")
        }
        "home" -> {
            out.add("الرئيسية" to "home")
            out.add("الإعدادات" to "settings")
        }
        "settings" -> {
            out.add("الإعدادات" to "settings")
            out.add("النسخ الاحتياطي" to "backup")
            out.add("تنبيهات الرصيد" to "balance_alerts")
        }
        "ahli", "bank_cards", "bank_ahli" -> {
            out.add("كروت البنوك" to "bank_cards")
            out.add("بنك الأهلي" to "bank_ahli")
            out.add("إضافة كارت" to "card_editor/null")
        }
        "visa_cards" -> {
            out.add("كروت الفيزا" to "visa_cards")
            out.add("إضافة كارت فيزا" to "visa_card_editor/null")
        }
        "installments" -> out.add("الأقساط" to "installments")
        "salary" -> out.add("المرتب" to "salary")
        "we", "etisalat", "vodafone" -> out.add("الريكوست" to "requests")
    }
    if (firstCardId != null) {
        out.add("قواعد الرسائل" to "sms_rules/$firstCardId")
        out.add("تفاصيل الكارت" to "card_detail/$firstCardId")
        out.add("تعديل الكارت" to "card_editor/$firstCardId")
    }
    out.add("ألوان الصفحات" to "page_colors")
    return out
}

/**
 * مركز إعدادات الصفحة: اسم الصفحة ولونها والرصيد الافتتاحي واختصارات
 * للوجهات المرتبطة بها.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSettingsScreen(
    pageKey: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
) {
    val viewModel: PageSettingsViewModel = hiltViewModel()
    val colorsJson by viewModel.pageColors.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val opening by viewModel.opening.collectAsStateWithLifecycle()

    LaunchedEffect(pageKey) { viewModel.load(pageKey) }

    val title = pageTitle(pageKey)
    val hex = PageColors.hex(colorsJson, pageKey)
    val swatch = PageColors.color(hex)
    val shortcuts = shortcutsFor(pageKey, cards.firstOrNull()?.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات الصفحة", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                hex + if (PageColors.isCustom(colorsJson, pageKey)) " · مخصص" else " · افتراضي",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (cards.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "عدد الكروت المرتبطة: ${cards.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (opening != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "الرصيد الافتتاحي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("${opening?.balance ?: 0.0}", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "الوجهات المرتبطة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    for ((label, route) in shortcuts) {
                        OutlinedButton(
                            onClick = { onNavigate(route) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }
    }
}
