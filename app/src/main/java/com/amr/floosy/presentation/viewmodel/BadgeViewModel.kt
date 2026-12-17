package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.BadgeEngine
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * شارة الريكوست: عدد بنود الإشعارات المجدولة المستحقة (مفعّلة وموعدها جاء)
 * + هل تنبيه الحد الأدنى للمركزي واجب الظهور. مستقلة تمامًا عن RequestViewModel.
 */
@HiltViewModel
class BadgeViewModel @Inject constructor(
    private val schedItemRepository: SchedItemRepository,
    private val requestMinRepository: RequestMinRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository,
    private val salaryPostRepository: SalaryPostRepository,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)

    val badge: StateFlow<Int> = combine(
        schedItemRepository.getAll(),
        salaryPostRepository.getAll(),
        smsIgnoreRepository.getAll(),
        requestMinRepository.get(),
        refreshTick,
    ) { items, salaries, ignores, min, _ ->
        val now = System.currentTimeMillis()
        val dismissed = ignores.map { it.key }
            .filter { it.startsWith(RequestEngine.SCHED_DONE_PREFIX) }
            .map { it.removePrefix(RequestEngine.SCHED_DONE_PREFIX) }
            .toSet()
        val salStamps = salaries.map {
            RequestEngine.SalaryStamp(it.dateTime, CentralEngine.parseDate(it.dateTime))
        }
        val dueSchedCount = runCatching {
            RequestEngine.due(items, salStamps, now, dismissed).size
        }.getOrDefault(0)
        val minDue = BadgeEngine.minShouldShow(min, now)
        BadgeEngine.total(0, dueSchedCount, minDue)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** إعادة حساب الشارة (تدفع تدفقًا جديدًا عبر كافة المصادر). */
    fun refresh() {
        refreshTick.value = refreshTick.value + 1
    }
}
