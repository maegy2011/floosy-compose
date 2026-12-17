package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.VisaMonthEngine
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * كشف حساب الفيزا الشهري: يقرأ رسايل البطاقة عبر SmsReader ويجمّعها بالشهر
 * في الذاكرة عبر VisaMonthEngine — بدون جدول Room جديد (نسخة حية من VisaMonthStore).
 */
@HiltViewModel
class VisaMonthViewModel @Inject constructor(
    private val repository: VisaCardRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _card = MutableStateFlow<VisaCard?>(null)
    val card: StateFlow<VisaCard?> = _card.asStateFlow()

    /** مفاتيح الأشهر المتاحة (yyyy-MM) مرتّبة تصاعديًا. */
    private val _months = MutableStateFlow<List<String>>(emptyList())
    val months: StateFlow<List<String>> = _months.asStateFlow()

    private val _selectedMonth = MutableStateFlow("")
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _rows = MutableStateFlow<List<VisaMonthEngine.VisaMonthRow>>(emptyList())
    val rows: StateFlow<List<VisaMonthEngine.VisaMonthRow>> = _rows.asStateFlow()

    /** كل صفوف البطاقة عبر كل الأشهر (خام بدون تجاوزات الشهر) — تُحسب مرة لكل تحميل. */
    private val _allRows = MutableStateFlow<List<VisaMonthEngine.VisaMonthRow>>(emptyList())
    val allRows: StateFlow<List<VisaMonthEngine.VisaMonthRow>> = _allRows.asStateFlow()

    /** كل مفاتيح الأشهر الخام المتاحة (yyyy-MM) مرتّبة تصاعديًا. */
    private val _allMonths = MutableStateFlow<List<String>>(emptyList())
    val allMonths: StateFlow<List<String>> = _allMonths.asStateFlow()

    private val _summary = MutableStateFlow(VisaMonthEngine.MonthSummary())
    val summary: StateFlow<VisaMonthEngine.MonthSummary> = _summary.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** إشعار الفوترة (SmsCutoff.notice) لما تكون بداية الفترة مش متظبطة. */
    private val _notice = MutableStateFlow("")
    val notice: StateFlow<String> = _notice.asStateFlow()

    private var cardId: String = ""
    private var loaded: Boolean = false
    private var byMonth: Map<String, List<VisaMonthEngine.VisaMonthRow>> = emptyMap()

    /** تحميل كشف البطاقة مرة واحدة لكل cardId، أو إعادة تحميل عند force. */
    fun load(cardId: String, force: Boolean = false) {
        if (cardId.isBlank()) return
        if (!force && loaded && this.cardId == cardId) return
        this.cardId = cardId
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            runCatching {
                val c = repository.getById(cardId)
                _card.value = c
                val account = c?.accountNo.orEmpty()
                val periodStart = c?.periodStart ?: 0L
                _notice.value = if (periodStart > 0L) "" else SmsCutoff.notice()
                val cutoff = SmsCutoff.card(periodStart = periodStart, openingStart = 0L)
                val msgs = withContext(Dispatchers.IO) {
                    SmsReader.invalidate()
                    SmsReader.read(appContext, cutoff)
                }
                val entries = msgs.map { VisaMonthEngine.SmsEntry(it.addr, it.body, it.dt) }
                val grouped = VisaMonthEngine.groupByMonth(entries, account)
                byMonth = grouped
                val keys = grouped.keys.toList()
                _months.value = keys
                _allMonths.value = keys
                _allRows.value = grouped.values.flatten().sortedByDescending { it.stamp }
                // نحافظ على الشهر المختار لو لسه موجود، وإلا آخر شهر متاح
                val keep = _selectedMonth.value.takeIf { it in keys } ?: keys.lastOrNull().orEmpty()
                selectMonthValue(keep)
            }.onSuccess {
                loaded = true
            }.onFailure {
                loaded = false
                _error.value = it.message ?: "تعذر تحميل كشف الشهر"
            }
            _loading.value = false
        }
    }

    /** إعادة القراءة من الرسايل (زر التحديث). */
    fun reload() {
        if (cardId.isNotBlank()) load(cardId, force = true)
    }

    fun selectMonth(key: String) {
        if (key == _selectedMonth.value) return
        if (key.isNotEmpty() && key !in byMonth) return
        selectMonthValue(key)
    }

    /** التنقل للشهر السابق (-1) أو التالي (+1) داخل قائمة الأشهر المتاحة. */
    fun shiftMonth(delta: Int) {
        val keys = _months.value
        if (keys.isEmpty()) return
        val idx = keys.indexOf(_selectedMonth.value)
        val next = if (idx < 0) keys.lastIndex else idx + delta
        if (next !in keys.indices) return
        selectMonthValue(keys[next])
    }

    private fun selectMonthValue(key: String) {
        _selectedMonth.value = key
        val list = byMonth[key].orEmpty()
        _rows.value = list
        _summary.value = VisaMonthEngine.summarize(key, list)
    }
}
