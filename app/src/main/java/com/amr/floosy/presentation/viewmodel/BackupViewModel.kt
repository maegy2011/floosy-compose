package com.amr.floosy.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.backup.BackupManager
import com.amr.floosy.data.backup.BackupSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val summary: BackupSummary? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    /** ينشئ نص JSON للنسخة الاحتياطية بالكامل (بدون كتابة ملف). */
    suspend fun buildExportJson(): Result<String> = runCatching { backupManager.exportJson() }

    /** يقرأ ملف نسخة ويستخرج ملخصه دون استيراد. */
    suspend fun readSummary(uri: Uri): Result<BackupSummary> = runCatching {
        backupManager.summarize(readText(uri))
    }

    /** يكتب النسخة الاحتياطية إلى الملف الذي اختاره المستخدم عبر SAF. */
    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, isError = false) }
            val result = runCatching {
                val json = backupManager.exportJson()
                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("تعذر فتح الملف للكتابة")
                out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                json.length
            }
            _state.update { current ->
                current.copy(
                    busy = false,
                    isError = result.isFailure,
                    message = result.fold(
                        { size -> "تم تصدير النسخة الاحتياطية ($size حرف)" },
                        { e -> "فشل التصدير: ${e.message ?: "خطأ غير معروف"}" }
                    )
                )
            }
        }
    }

    /** يقرأ ملف JSON ويستورد كل البيانات والإعدادات. */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, isError = false) }
            val result = runCatching {
                val text = readText(uri)
                backupManager.importJson(text)
            }
            _state.update { current ->
                current.copy(
                    busy = false,
                    isError = result.isFailure,
                    summary = result.getOrNull(),
                    message = result.fold(
                        { s -> "تم الاستيراد: ${s.describe()}" },
                        { e -> "فشل الاستيراد: ${e.message ?: "خطأ غير معروف"}" }
                    )
                )
            }
        }
    }

    /** يمسح رسالة الـ Snackbar بعد عرضها. */
    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun readText(uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("تعذر قراءة الملف")
        return input.use { it.readBytes().toString(Charsets.UTF_8) }
    }
}
