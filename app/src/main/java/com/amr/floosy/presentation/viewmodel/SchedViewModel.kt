package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.domain.model.SchedItem
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SchedViewModel @Inject constructor(
    private val repository: SchedItemRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository,
    private val salaryPostRepository: SalaryPostRepository
) : ViewModel() {

    val items: StateFlow<List<SchedItem>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<SchedItem>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<SchedItem>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<SchedItem>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<SchedItem>>)

    /** البنود المستحقة الآن (مع مراعاة المرتبات والشهرية والمُنجَز). */
    val dueItems: StateFlow<List<RequestEngine.Due>> = combine(
        repository.getAll(),
        salaryPostRepository.getAll(),
        smsIgnoreRepository.getAll()
    ) { items, salaries, ignores ->
        val dismissed = ignores.map { it.key }
            .filter { it.startsWith(RequestEngine.SCHED_DONE_PREFIX) }
            .map { it.removePrefix(RequestEngine.SCHED_DONE_PREFIX) }
            .toSet()
        val salStamps = salaries.map {
            RequestEngine.SalaryStamp(it.dateTime, CentralEngine.parseDate(it.dateTime))
        }
        RequestEngine.due(items, salStamps, System.currentTimeMillis(), dismissed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(item: SchedItem) {
        viewModelScope.launch { runCatching { repository.insert(item) } }
    }

    /** إضافة بند جديد بمعرّف مولّد. */
    fun addNew(text: String, mode: Int, dt: String, repeat: Boolean) {
        val tx = text.trim()
        if (tx.isEmpty()) return
        val id = "s" + UUID.randomUUID().toString().replace("-", "")
        add(SchedItem(id = id, text = tx, mode = mode, dt = dt, repeat = repeat, enabled = true))
    }

    fun update(item: SchedItem) {
        viewModelScope.launch { runCatching { repository.update(item) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    fun toggle(item: SchedItem) {
        viewModelScope.launch {
            runCatching { repository.update(item.copy(enabled = !item.enabled)) }
        }
    }

    /** تعليم تنبيه مستحق كمنفذ — يُسجَّل في sms_ignores بمفتاح sched_done:. */
    fun dismissDue(key: String) {
        viewModelScope.launch {
            runCatching {
                smsIgnoreRepository.insert(
                    SmsIgnore(
                        key = RequestEngine.SCHED_DONE_PREFIX + key,
                        stamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }
}
