package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.data.sms.SmsRuleMatcher
import com.amr.floosy.domain.engine.RuleTemplateEngine
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.NearMissRepository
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

/** نتيجة معاينة القاعدة: مطابقات + قريبة غير مطابقة من رسائل النطاق. */
data class RulePreviewResult(
    val text: String = "",
    val matched: Int = 0,
    val near: Int = 0,
    val total: Int = 0
)

/** عدّادا قاعدة محفوظة: المطابق وغير المطابق القريب (نظير RuleNear.countExact). */
data class RuleCounts(
    val matched: Int = 0,
    val near: Int = 0
)

/** رسالة معروضة في قائمة معاينة القاعدة (نظير RulePreview.Item). */
data class RulePreviewMessage(
    val addr: String,
    val dateTime: String,
    val body: String
)

/** قائمة رسائل قاعدة للمعاينة (نظير RulePreviewUi). */
data class RuleMessageList(
    val ruleText: String,
    val matched: Boolean,
    val items: List<RulePreviewMessage>
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SmsRulesViewModel @Inject constructor(
    private val repository: SmsRuleRepository,
    private val nearMissRepository: NearMissRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val cardId = MutableStateFlow("")

    val rules: StateFlow<List<SmsRule>> = cardId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(emptyList()) else repository.getByCard(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** عدد الرسائل القريبة غير المطابقة المنتظرة مراجعة لنطاق البطاقة (نظير NearMissStore.count). */
    val pendingNearMiss: StateFlow<Int> = cardId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(0)
            else nearMissRepository.getAll().map { list -> list.count { it.scope == id } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _preview = MutableStateFlow(RulePreviewResult())
    val preview: StateFlow<RulePreviewResult> = _preview.asStateFlow()

    private val _bodies = MutableStateFlow<List<SmsReader.Msg>>(emptyList())

    /** عدّادات كل قاعدة محفوظة: مطابق / غير مطابق قريب. */
    val ruleCounts: StateFlow<Map<String, RuleCounts>> = combine(rules, _bodies) { list, msgs ->
        val texts = msgs.map { it.body }
        val out = HashMap<String, RuleCounts>(list.size)
        for (r in list) {
            out[r.id] = RuleCounts(
                matched = SmsRuleMatcher.previewCount(r.text, texts),
                near = SmsRuleMatcher.previewNearCount(r.text, texts)
            )
        }
        out
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _messageList = MutableStateFlow<RuleMessageList?>(null)
    val messageList: StateFlow<RuleMessageList?> = _messageList.asStateFlow()

    private var previewJob: Job? = null
    private var countsJob: Job? = null

    fun selectCard(cardId: String) {
        this.cardId.value = cardId
        resetPreview()
        _messageList.value = null
        refreshCounts()
    }

    /** يعيد قراءة الرسائل ثم يعيد حساب عدّادات كل القواعد المحفوظة. */
    fun refreshCounts() {
        countsJob?.cancel()
        countsJob = viewModelScope.launch {
            val bodies = runCatching {
                withContext(Dispatchers.IO) {
                    SmsReader.invalidate()
                    SmsReader.read(appContext, SmsCutoff.ago())
                }
            }.getOrDefault(emptyList())
            _bodies.value = bodies
        }
    }

    /** فتح قائمة رسائل المعاينة (المطابقة أو القريبة غير المطابقة) لنص قاعدة. */
    fun openPreviewText(ruleText: String, matched: Boolean) {
        val clean = ruleText.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val items = runCatching {
                withContext(Dispatchers.IO) { buildMessageList(clean, matched) }
            }.getOrDefault(emptyList())
            _messageList.value = RuleMessageList(clean, matched, items)
        }
    }

    fun openPreview(rule: SmsRule, matched: Boolean) = openPreviewText(rule.text, matched)

    fun closePreview() {
        _messageList.value = null
    }

    /** نفس منطق collectExact/collectTemplate: المطابق أو القريب مرتبًا بالدرجة وأول 20. */
    private fun buildMessageList(ruleText: String, matched: Boolean): List<RulePreviewMessage> {
        val msgs = SmsReader.read(appContext, SmsCutoff.ago())
        val parts = SmsRuleMatcher.ruleKeys(ruleText)
        val picked: List<SmsReader.Msg> = if (matched) {
            msgs.filter { SmsRuleMatcher.matches(ruleText, it.body) }.take(MAX_PREVIEW)
        } else {
            msgs.filter { SmsRuleMatcher.isNear(ruleText, it.body) }
                .sortedByDescending { SmsRuleMatcher.nearScore(it.body, parts) }
                .take(MAX_PREVIEW)
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return picked.map { m ->
            var body = m.body.trim()
            if (body.length > 160) body = body.substring(0, 160) + "…"
            RulePreviewMessage(
                addr = m.addr.ifBlank { "—" },
                dateTime = if (m.dt > 0L) fmt.format(Date(m.dt)) else "—",
                body = body
            )
        }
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

    companion object {
        private const val MAX_PREVIEW = 20
    }
}
