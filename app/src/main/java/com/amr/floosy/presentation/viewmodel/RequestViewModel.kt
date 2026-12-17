package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.BadgeEngine
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.domain.model.RequestMin
import com.amr.floosy.domain.model.RequestTemplate
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** رسالة ريكوست مطابقة: المفتاح + النص + التاريخ + الطابع. */
data class RequestAlert(
    val key: String,
    val body: String,
    val dateTime: String,
    val stamp: Long
)

@HiltViewModel
class RequestViewModel @Inject constructor(
    private val templateRepository: RequestTemplateRepository,
    private val minRepository: RequestMinRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository,
    private val schedItemRepository: SchedItemRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val centralCardRepository: CentralCardRepository,
    private val centralRuleRepository: CentralRuleRepository,
    private val centralManualRepository: CentralManualRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val installmentPostedRepository: InstallmentPostedRepository,
    private val openingRepository: OpeningRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val templates: StateFlow<List<RequestTemplate>> = templateRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templatesUiState: StateFlow<UiState<List<RequestTemplate>>> = templateRepository.getAll()
        .map { UiState.Success(it) as UiState<List<RequestTemplate>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<RequestTemplate>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<RequestTemplate>>)

    val min: StateFlow<RequestMin?> = minRepository.get()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _alerts = MutableStateFlow<List<RequestAlert>>(emptyList())
    val alerts: StateFlow<List<RequestAlert>> = _alerts.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // ─── آخر مشاهدة والشارة (نظير RequestStore.getSeen/setSeen/setBadge) ───
    private val meta = appContext.getSharedPreferences("req_meta", Context.MODE_PRIVATE)

    private val _seen = MutableStateFlow(meta.getLong("seen", 0L))
    val seen: StateFlow<Long> = _seen.asStateFlow()

    private val _badge = MutableStateFlow(meta.getInt("badge", 0))
    val badge: StateFlow<Int> = _badge.asStateFlow()

    /** عدد التنبيهات الأحدث من آخر مشاهدة (نظير BadgeEngine.newCount). */
    private val _newCount = MutableStateFlow(0)
    val newCount: StateFlow<Int> = _newCount.asStateFlow()

    /** الرصيد اللحظي الحقيقي للمركزي (لتنبيه الحد الأدنى). */
    private val _centralBalance = MutableStateFlow(0.0)
    val centralBalance: StateFlow<Double> = _centralBalance.asStateFlow()

    private fun recountNew() {
        _newCount.value = BadgeEngine.newCount(_alerts.value.map { it.stamp }, _seen.value)
    }

    /** حفظ آخر مشاهدة وتصفير الشارة — يُنادى عند فتح شاشة الريكوست. */
    fun setSeen(stamp: Long = System.currentTimeMillis()) {
        meta.edit().putLong("seen", stamp).apply()
        _seen.value = stamp
        setBadge(0)
        recountNew()
    }

    fun setBadge(value: Int) {
        val safe = value.coerceAtLeast(0)
        meta.edit().putInt("badge", safe).apply()
        _badge.value = safe
    }

    /** إعادة حساب شارة "الجديد" + المستحق + الحد الأدنى (نظير RequestBadge.refresh). */
    fun refreshBadge() {
        viewModelScope.launch { recomputeBadge() }
    }

    private suspend fun recomputeBadge() {
        runCatching {
            val now = System.currentTimeMillis()
            val newAlerts = BadgeEngine.newCount(_alerts.value.map { it.stamp }, _seen.value)
            _newCount.value = newAlerts
            val ignores = runCatching { smsIgnoreRepository.getAll().first() }.getOrDefault(emptyList())
            val dismissed = ignores.map { it.key }
                .filter { it.startsWith(RequestEngine.SCHED_DONE_PREFIX) }
                .map { it.removePrefix(RequestEngine.SCHED_DONE_PREFIX) }
                .toSet()
            val items = runCatching { schedItemRepository.getAll().first() }.getOrDefault(emptyList())
            val salaries = runCatching { salaryPostRepository.getAll().first() }.getOrDefault(emptyList())
            val salStamps = salaries.map {
                RequestEngine.SalaryStamp(it.dateTime, CentralEngine.parseDate(it.dateTime))
            }
            val dueSched = runCatching {
                RequestEngine.due(items, salStamps, now, dismissed).size
            }.getOrDefault(0)
            val balance = computeCentralBalance(
                context = appContext,
                centralCardRepository = centralCardRepository,
                centralRuleRepository = centralRuleRepository,
                centralManualRepository = centralManualRepository,
                salaryPostRepository = salaryPostRepository,
                installmentPlanRepository = installmentPlanRepository,
                installmentPostedRepository = installmentPostedRepository,
                openingRepository = openingRepository,
                now = now,
            )
            _centralBalance.value = balance
            val minVal = runCatching { minRepository.getOnce() }.getOrNull()
            val minDue = minVal != null && RequestEngine.shouldShow(
                minVal.threshold, balance, minVal.dismissed,
                minVal.hasDismissed, minVal.snoozedUntil, now
            )
            setBadge(BadgeEngine.total(newAlerts, dueSched, minDue))
        }
    }

    /** حذف التثبيت والتجاهل الأقدم من 30 يومًا (نظير RequestStore.purgeOlderThan). */
    private suspend fun purgeOlderThan(cutoff: Long) {
        runCatching {
            val prefs = appContext.getSharedPreferences("req_pin", Context.MODE_PRIVATE)
            val pins = prefs.getStringSet("s", emptySet())?.toSet() ?: emptySet()
            val kept = pins.filter { !isOlderThan(it, cutoff) }.toSet()
            if (kept.size != pins.size) prefs.edit().putStringSet("s", kept).apply()
        }
        runCatching {
            val all = smsIgnoreRepository.getAll().first()
            val kept = ArrayList<SmsIgnore>()
            var changed = false
            for (item in all) {
                val isSched = item.key.startsWith(RequestEngine.SCHED_DONE_PREFIX)
                if (!isSched && isOlderThan(item.key, cutoff)) {
                    changed = true
                    continue
                }
                kept.add(item)
            }
            if (changed) {
                smsIgnoreRepository.clear()
                for (item in kept) smsIgnoreRepository.insert(item)
            }
        }
    }

    private fun isOlderThan(key: String, cutoff: Long): Boolean {
        val stamp = key.substringBefore('_').toLongOrNull() ?: return false
        return stamp < cutoff
    }

    /** إعادة تحميل الرسائل المطابقة للقوالب داخل نافذة 30 يومًا. */
    fun refresh() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            runCatching {
                val tpl = templateRepository.getAll().first().map { it.text }
                val ignored = smsIgnoreRepository.getAll().first().map { it.key }.toSet()
                val cutoff = System.currentTimeMillis() - RequestEngine.WINDOW_30
                purgeOlderThan(cutoff)
                // مسح الكاش حتى نجيب أحدث الرسائل
                SmsReader.invalidate()
                val msgs = withContext(Dispatchers.IO) { SmsReader.read(appContext, cutoff) }
                val fmt = SimpleDateFormat(RequestEngine.FMT, Locale.US)
                val out = ArrayList<RequestAlert>()
                if (tpl.isNotEmpty()) {
                    for (m in msgs) {
                        val body = m.body
                        if (body.isBlank()) continue
                        if (RequestEngine.firstMatch(tpl, body) == null) continue
                        val key = m.dt.toString() + "_" + body.hashCode()
                        if (key in ignored) continue
                        out.add(
                            RequestAlert(
                                key = key,
                                body = body,
                                dateTime = fmt.format(Date(m.dt)),
                                stamp = m.dt
                            )
                        )
                    }
                }
                _alerts.value = out.sortedByDescending { it.stamp }
                recomputeBadge()
            }.onFailure {
                _error.value = it.message ?: "خطأ في تحميل الرسايل"
            }
            _loading.value = false
        }
    }

    /** تجاهل رسالة: تُحفظ في sms_ignores وتختفي من القائمة. */
    fun ignoreAlert(key: String) {
        viewModelScope.launch {
            runCatching {
                smsIgnoreRepository.insert(SmsIgnore(key = key, stamp = System.currentTimeMillis()))
                _alerts.value = _alerts.value.filter { it.key != key }
            }
        }
    }

    fun addTemplate(template: RequestTemplate) {
        viewModelScope.launch { runCatching { templateRepository.insert(template) } }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { runCatching { templateRepository.deleteById(id) } }
    }

    fun upsertMin(min: RequestMin) {
        viewModelScope.launch { runCatching { minRepository.upsert(min) } }
    }

    fun setThreshold(threshold: Double) {
        viewModelScope.launch {
            runCatching {
                val current = minRepository.getOnce() ?: RequestMin()
                minRepository.upsert(current.copy(threshold = threshold))
            }
        }
    }

    fun setDismissed(dismissed: Double, hasDismissed: Boolean = true) {
        viewModelScope.launch {
            runCatching {
                val current = minRepository.getOnce() ?: RequestMin()
                minRepository.upsert(current.copy(dismissed = dismissed, hasDismissed = hasDismissed))
            }
        }
    }

    /** تأجيل تنبيه الحد الأدنى لعدد ساعات من الآن. */
    fun snooze(hours: Int = 24) {
        viewModelScope.launch {
            runCatching {
                val current = minRepository.getOnce() ?: RequestMin()
                val until = System.currentTimeMillis() + hours * 3600L * 1000L
                minRepository.upsert(current.copy(snoozedUntil = until))
            }
        }
    }

    fun clearSnooze() {
        viewModelScope.launch {
            runCatching {
                val current = minRepository.getOnce() ?: RequestMin()
                minRepository.upsert(current.copy(snoozedUntil = 0L))
            }
        }
    }
}
