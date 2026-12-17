package com.amr.floosy.presentation.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.backup.BackupManager
import com.amr.floosy.data.backup.BackupScope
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
    val summary: BackupSummary? = null,
    /** آخر ملف نسخة صدّرناه (اسم الملف أو الـ URI) — نظير BackupHelper.lastPath. */
    val lastBackup: String? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    private val prefs = context.getSharedPreferences("floosy_ui", Context.MODE_PRIVATE)

    init {
        _state.update {
            it.copy(lastBackup = prefs.getString(KEY_LAST_BACKUP, null))
        }
    }

    /** ينشئ نص JSON للنسخة الاحتياطية بالكامل (بدون كتابة ملف). */
    suspend fun buildExportJson(
        includeImages: Boolean = true,
        includeSms: Boolean = false,
        scope: BackupScope = BackupScope.ALL
    ): Result<String> = runCatching { backupManager.exportJson(includeImages, includeSms, scope) }

    /** يقرأ ملف نسخة ويستخرج ملخصه دون استيراد. */
    suspend fun readSummary(uri: Uri): Result<BackupSummary> = runCatching {
        backupManager.summarize(readText(uri))
    }

    /** يكتب النسخة الاحتياطية إلى الملف الذي اختاره المستخدم عبر SAF. */
    fun exportTo(
        uri: Uri,
        includeImages: Boolean = true,
        includeSms: Boolean = false,
        scope: BackupScope = BackupScope.ALL
    ) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, isError = false) }
            var savedName: String? = null
            val result = runCatching {
                val json = backupManager.exportJson(includeImages, includeSms, scope)
                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("تعذر فتح الملف للكتابة")
                out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                // SAF مش بيدي مسار ملف حقيقي، فبنحفظ اسم الملف المعروض (أو الـ URI) زي lastPath القديم.
                savedName = displayName(uri) ?: uri.toString()
                val summary = backupManager.summarize(json)
                val counts = buildString {
                    if (summary.imageCount > 0) append(" — صور: ${summary.imageCount}")
                    if (summary.smsCount > 0) append(" — رسايل: ${summary.smsCount}")
                }
                "تم تصدير النسخة الاحتياطية (${json.length} حرف)$counts"
            }
            if (result.isSuccess && savedName != null) {
                prefs.edit().putString(KEY_LAST_BACKUP, savedName).apply()
            }
            _state.update { current ->
                current.copy(
                    busy = false,
                    isError = result.isFailure,
                    lastBackup = if (result.isSuccess) (savedName ?: current.lastBackup) else current.lastBackup,
                    message = result.fold(
                        { msg -> msg },
                        { e -> "فشل التصدير: ${e.message ?: "خطأ غير معروف"}" }
                    )
                )
            }
        }
    }

    /** يقرأ ملف JSON ويستورد كل البيانات والإعدادات. */
    fun importFrom(uri: Uri, scope: BackupScope = BackupScope.ALL) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, isError = false) }
            val result = runCatching {
                val text = readText(uri)
                backupManager.importJson(text, scope)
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

    /** اسم الملف المعروض لـ SAF URI (نظير اسم ملف BackupHelper.lastPath). */
    private fun displayName(uri: Uri): String? {
        val queried = runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) c.getString(idx) else null
                    } else null
                }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val KEY_LAST_BACKUP = "last_backup_path"
    }
}
