package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.OpLineEngine
import com.amr.floosy.domain.model.OpMode
import com.amr.floosy.domain.repository.OpModeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * أوضاع سطور العمليات (عرض واحتساب / عرض بدون احتساب / إخفاء) — بديل OpModeStore القديم.
 * المخزن هو جدول op_modes في Room عبر OpModeRepository، والقراءة من كاش محلي سريع.
 * معرّف الصف = bank + "|" + opKey (OpLineEngine.modeId).
 */
@HiltViewModel
class OpModeViewModel @Inject constructor(
    private val repository: OpModeRepository
) : ViewModel() {

    private val _modes = MutableStateFlow<List<OpMode>>(emptyList())
    val modes: StateFlow<List<OpMode>> = _modes.asStateFlow()

    /** كاش id -> mode لتسريع القراءة المتكررة داخل الرسم. */
    private val cache = HashMap<String, Int>()

    init {
        viewModelScope.launch {
            runCatching {
                repository.getAll().collectLatest { list ->
                    cache.clear()
                    for (m in list) cache[m.id] = m.mode
                    _modes.value = list
                }
            }
        }
    }

    /** إعادة تحميل لقطة حالية من المستودع وتحديث الكاش (المراقبة الحية شغّالة من init). */
    fun loadAll() {
        viewModelScope.launch {
            runCatching {
                val list = repository.getAll().first()
                cache.clear()
                for (m in list) cache[m.id] = m.mode
                _modes.value = list
            }
        }
    }

    /** وضع السطر المحفوظ (من الكاش)، أو 0 = عرض واحتساب لو غير محفوظ. */
    fun getMode(bank: String, opKey: String): Int =
        cache[OpLineEngine.modeId(bank, opKey)] ?: OpLineEngine.MODE_NORMAL

    /**
     * تعيين وضع سطر: الوضع 0 (العادي) يُحذف به الصف من المخزن (الغياب = عادي)،
     * والوضعان 1 و 2 يُحفظان. الكاش يتحدث فورًا لاستجابة فورية في الرسم.
     */
    fun setMode(bank: String, opKey: String, mode: Int) {
        val id = OpLineEngine.modeId(bank, opKey)
        cache[id] = mode
        viewModelScope.launch {
            runCatching {
                if (mode == OpLineEngine.MODE_NORMAL) {
                    repository.deleteById(id)
                } else {
                    repository.upsert(
                        OpMode(id = id, bank = bank, opKey = opKey, mode = mode)
                    )
                }
            }
        }
    }
}
