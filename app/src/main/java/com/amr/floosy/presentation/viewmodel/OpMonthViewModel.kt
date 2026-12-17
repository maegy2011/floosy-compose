package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.OpLineEngine
import com.amr.floosy.domain.model.OpMonth
import com.amr.floosy.domain.repository.OpMonthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * تجاوز شهر عملية الفيزا — بديل OpMonthStore القديم.
 * المخزن هو جدول op_months في Room عبر OpMonthRepository، والقراءة من كاش محلي سريع.
 * معرّف الصف = cardId + "|" + opKey (OpLineEngine.monthId)، والقيمة شهر yyyy-MM.
 * الغياب يعني إبقاء العملية في شهر تاريخها الأصلي.
 */
@HiltViewModel
class OpMonthViewModel @Inject constructor(
    private val repository: OpMonthRepository
) : ViewModel() {

    private val _overrides = MutableStateFlow<List<OpMonth>>(emptyList())
    val overrides: StateFlow<List<OpMonth>> = _overrides.asStateFlow()

    /** كاش id -> month لتسريع القراءة المتكررة داخل الرسم. */
    private val cache = HashMap<String, String>()

    init {
        viewModelScope.launch {
            runCatching {
                repository.getAll().collectLatest { list ->
                    cache.clear()
                    for (m in list) if (m.month.isNotBlank()) cache[m.id] = m.month
                    _overrides.value = list
                }
            }
        }
    }

    /** إعادة تحميل لقطة حالية من المستودع وتحديث الكاش. */
    fun loadAll() {
        viewModelScope.launch {
            runCatching {
                val list = repository.getAll().first()
                cache.clear()
                for (m in list) if (m.month.isNotBlank()) cache[m.id] = m.month
                _overrides.value = list
            }
        }
    }

    /** الشهر المُجاوَز إليه (yyyy-MM)، أو null إن لم يوجد تجاوز. */
    fun getMonth(cardId: String, opKey: String): String? =
        cache[OpLineEngine.monthId(cardId, opKey)]?.takeIf { it.isNotBlank() }

    /**
     * تعيين شهر عملية: شهر فارغ/فاضي يحذف التجاوز (يرجع لشهر التاريخ)،
     * وغير الفاضي يُحفظ في op_months. الكاش والحالة يتحدثان فورًا.
     */
    fun setMonth(cardId: String, opKey: String, month: String?) {
        val target = month?.trim().orEmpty()
        if (target.isEmpty()) {
            clearMonth(cardId, opKey)
            return
        }
        val id = OpLineEngine.monthId(cardId, opKey)
        cache[id] = target
        _overrides.value = _overrides.value.filterNot { it.id == id } +
            OpMonth(id = id, cardId = cardId, opKey = opKey, month = target)
        viewModelScope.launch {
            runCatching {
                repository.upsert(
                    OpMonth(id = id, cardId = cardId, opKey = opKey, month = target)
                )
            }
        }
    }

    /** حذف تجاوز الشهر لعملية (رجوعها لشهر تاريخها الأصلي). */
    fun clearMonth(cardId: String, opKey: String) {
        val id = OpLineEngine.monthId(cardId, opKey)
        cache.remove(id)
        _overrides.value = _overrides.value.filterNot { it.id == id }
        viewModelScope.launch {
            runCatching {
                repository.deleteById(id)
            }
        }
    }
}
