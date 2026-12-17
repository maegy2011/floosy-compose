package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.backup.ScreenBackupManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * حالة كارت «باك اب — الصفحة» (نظير BackupCardUi القديم):
 * تصدير / استيراد / استعراض بيانات الصفحة فقط في ملف باسم نطاقها.
 */
@HiltViewModel
class ScreenBackupViewModel @Inject constructor(
    private val manager: ScreenBackupManager
) : ViewModel() {

    private val _lastPath = MutableStateFlow("")
    val lastPath: StateFlow<String> = _lastPath.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private val _preview = MutableStateFlow("")
    val preview: StateFlow<String> = _preview.asStateFlow()

    private val _pendingFile = MutableStateFlow("")
    val pendingFile: StateFlow<String> = _pendingFile.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun load(scope: ScreenBackupManager.Scope) {
        _lastPath.value = manager.lastPath(scope)
        _message.value = ""
        _preview.value = ""
        _pendingFile.value = ""
    }

    fun export(scope: ScreenBackupManager.Scope) {
        viewModelScope.launch {
            _busy.value = true
            runCatching { manager.export(scope) }
                .onSuccess {
                    _lastPath.value = it
                    _message.value = "اتحفظ: $it"
                }
                .onFailure { _message.value = "فشل التصدير: ${it.message}" }
            _busy.value = false
        }
    }

    /** يجهّز ملف أحدث نسخة للاستيراد (بعد تأكيد المستخدم). */
    fun prepareRestore(scope: ScreenBackupManager.Scope) {
        val f = manager.newest(scope)
        if (f == null) {
            _message.value = "لا يوجد باك اب لهذا الفرع"
            _pendingFile.value = ""
        } else {
            _pendingFile.value = f.absolutePath
        }
    }

    fun cancelRestore() { _pendingFile.value = "" }

    fun confirmRestore(scope: ScreenBackupManager.Scope) {
        val path = _pendingFile.value
        _pendingFile.value = ""
        if (path.isEmpty()) return
        viewModelScope.launch {
            _busy.value = true
            val file = java.io.File(path)
            runCatching {
                if (file.length() > 20L * 1024 * 1024) throw IllegalStateException("الملف كبير جدًا")
                manager.restore(scope, file.readText(Charsets.UTF_8))
            }
                .onSuccess {
                    _lastPath.value = file.absolutePath
                    _message.value = it
                }
                .onFailure { _message.value = "فشل الاسترجاع: ${it.message}" }
            _busy.value = false
        }
    }

    fun view(scope: ScreenBackupManager.Scope) {
        val f = manager.newest(scope)
        if (f == null) {
            _message.value = "لا يوجد باك اب لهذا الفرع"
            _preview.value = ""
        } else {
            _preview.value = manager.describe(f)
        }
    }

    fun dismissPreview() { _preview.value = "" }
    fun dismissMessage() { _message.value = "" }
}
