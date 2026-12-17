package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.data.sms.SmsRuleMatcher
import com.amr.floosy.domain.engine.RuleTemplateEngine
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.SmsRuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/** نتيجة معاينة القاعدة: مطابقات + قريبة غير مطابقة من رسائل النطاق. */
data class RulePreviewResult(
    val text: String = "",
    val matched: Int = 0,
    val near: Int = 0,
    val total: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SmsRulesViewModel @Inject constructor(
    private val repository: SmsRuleRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val cardId = MutableStateFlow("")

    val rules: StateFlow<List<SmsRule>> = cardId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(emptyList()) else repository.getByCard(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _preview = MutableStateFlow(RulePreviewResult())
    val preview: StateFlow<RulePreviewResult> = _preview.asStateFlow()

    private var previewJob: Job? = null

    fun selectCard(cardId: String) {
        this.cardId.value = cardId
        resetPreview()
    }

    fun add(text: String, kind: String) {
        val id = cardId.value
        val clean = text.trim()
        if (id.isEmpty() || clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                repository.insert(
                    SmsRule(
                        id = "r" + UUID.randomUUID().toString().replace("-", ""),
                        cardId = id,
                        text = clean,
                        kind = kind.ifBlank { "خصم" },
                        created = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun update(rule: SmsRule) {
        viewModelScope.launch { runCatching { repository.update(rule) } }
    }

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    /**
     * معاينة القاعدة أثناء الكتابة: تمنع الطلبات المتلاحقة (debounce 200ms)
     * وتعدّ الرسايل المطابقة والقريبة من رسائل آخر 180 يوم.
     */
    fun preview(text: String) {
        val candidate = text.trim()
        previewJob?.cancel()
        if (candidate.isEmpty()) {
            _preview.value = RulePreviewResult()
            return
        }
        previewJob = viewModelScope.launch {
            try {
                delay(200)
                val result = runCatching {
                    val bodies = withContext(Dispatchers.IO) {
                        SmsReader.read(appContext, SmsCutoff.ago()).map { it.body }
                    }
                    RulePreviewResult(
                        text = candidate,
                        matched = SmsRuleMatcher.previewCount(candidate, bodies),
                        near = SmsRuleMatcher.previewNearCount(candidate, bodies),
                        total = bodies.size
                    )
                }.getOrElse { RulePreviewResult(text = candidate) }
                _preview.value = result
            } catch (_: Exception) {
            }
        }
    }

    fun resetPreview() {
        previewJob?.cancel()
        _preview.value = RulePreviewResult()
    }

    /** تحويل نص رسالة حقيقية إلى قالب تلقائي بـ# (autoHash). */
    fun autoTemplate(text: String): String = RuleTemplateEngine.autoTemplate(text)
}
