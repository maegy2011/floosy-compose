package com.amr.floosy.presentation.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.presentation.theme.PageColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PageColorsViewModel @Inject constructor(
    private val appPreferences: AppPreferences
) : ViewModel() {

    val pageColors: StateFlow<String> = appPreferences.pageColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setPageColor(page: String, hex: String) {
        viewModelScope.launch {
            runCatching {
                val current = pageColors.value
                appPreferences.setPageColors(PageColors.withColor(current, page, hex))
            }
        }
    }

    fun clearPage(page: String) {
        viewModelScope.launch {
            runCatching {
                appPreferences.setPageColors(PageColors.clearColor(pageColors.value, page))
            }
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            runCatching { appPreferences.setPageColors("") }
        }
    }
}

/** شاشة ألوان الصفحات: لون هيدر واحد لكل صفحة + إعادة تعيين. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageColorsScreen(
    onBack: () -> Unit,
    viewModel: PageColorsViewModel = hiltViewModel(),
) {
    val json by viewModel.pageColors.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }
    // نافذة اللون المخصص (كود سداسي) — نظير showColorPop في SettingsActivity
    var customPage by remember { mutableStateOf<String?>(null) }
    var hexInput by remember { mutableStateOf("") }
    var hexError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ألوان الصفحات", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    TextButton(onClick = { showResetDialog = true }) { Text("إعادة التعيين") }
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
            for (page in PageColors.pages()) {
                val currentHex = PageColors.hex(json, page)
                val isCustom = PageColors.isCustom(json, page)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PageColors.color(currentHex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    PageColors.label(page),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    currentHex + if (isCustom) " · مخصص" else " · افتراضي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isCustom) {
                                TextButton(onClick = { viewModel.clearPage(page) }) { Text("افتراضي") }
                            }
                            TextButton(onClick = {
                                customPage = page
                                hexInput = currentHex
                                hexError = null
                            }) { Text("لون مخصص") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (preset in PageColors.PRESETS) {
                                val selected = preset.equals(currentHex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(PageColors.color(preset))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.setPageColor(page, preset) }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("إعادة تعيين كل الألوان")
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("إعادة التعيين") },
            text = { Text("ترجع كل ألوان الصفحات للافتراضي؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAll()
                    showResetDialog = false
                }) { Text("إعادة التعيين") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            },
        )
    }

    customPage?.let { page ->
        AlertDialog(
            onDismissRequest = { customPage = null },
            title = { Text("لون صفحة ${PageColors.label(page)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (hexInput.matches(Regex("^#[0-9A-Fa-f]{6}$")))
                                    PageColors.color(hexInput)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = {
                            hexInput = it.trim().uppercase()
                            hexError = null
                        },
                        label = { Text("كود اللون (#RRGGBB)") },
                        isError = hexError != null,
                        supportingText = { hexError?.let { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val hex = hexInput.trim().uppercase()
                    if (!hex.matches(Regex("^#[0-9A-F]{6}$"))) {
                        hexError = "اكتب اللون بصيغة #RRGGBB"
                    } else {
                        viewModel.setPageColor(page, hex)
                        customPage = null
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { customPage = null }) { Text("إلغاء") }
            },
        )
    }
}
