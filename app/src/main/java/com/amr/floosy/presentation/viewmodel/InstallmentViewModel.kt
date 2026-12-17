package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.InstallmentPosted
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class InstallmentViewModel @Inject constructor(
    private val repository: InstallmentPlanRepository,
    private val bankCardRepository: BankCardRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val postedRepository: InstallmentPostedRepository
) : ViewModel() {

    private val _cardId = MutableStateFlow<String?>(null)
    val selectedCardId: StateFlow<String?> = _cardId.asStateFlow()

    // كل الكروت — لما مفيش كارت محدد نعرض أقساط كل الكروت
    val cards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // تواريخ المرتب المسجلة (SalaryPost.dateTime) — محرك التقسيط يستخدمها في وضع المرتب
    val salaryDates: StateFlow<List<String>> = salaryPostRepository.getAll()
        .map { posts -> posts.map { it.dateTime } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val plans: StateFlow<List<InstallmentPlan>> = _cardId.flatMapLatest { id ->
        if (!id.isNullOrBlank()) {
            repository.getByCard(id)
        } else {
            bankCardRepository.getAll().flatMapLatest { all ->
                if (all.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(all.map { repository.getByCard(it.id) }) { lists ->
                        lists.flatMap { it }
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<InstallmentPlan>>> = plans
        .map { UiState.Success(it) as UiState<List<InstallmentPlan>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<InstallmentPlan>>) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            UiState.Loading as UiState<List<InstallmentPlan>>
        )

    // الشهور الناقصة من جدول المرتب للخطط المرتبطة بالمرتب
    val salaryGaps: StateFlow<List<String>> = combine(plans, salaryDates) { current, dates ->
        val cal = Calendar.getInstance()
        InstallmentEngine.salaryGaps(
            current,
            dates,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salaryGapsMessage: StateFlow<String> = salaryGaps
        .map { InstallmentEngine.gapsMsg(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        // ترحيل تلقائي: أي قسط مستحق <= اليوم يزيد posted تلقائيًا
        viewModelScope.launch {
            combine(plans, salaryDates) { current, dates -> current to dates }
                .collect { (current, dates) ->
                    val due = InstallmentEngine.settle(current, dates, System.currentTimeMillis())
                    due.forEach { plan ->
                        runCatching {
                            repository.update(plan)
                            recordPosted(current.firstOrNull { it.id == plan.id }, plan)
                        }
                    }
                }
        }
    }

    fun selectCard(cardId: String) {
        _cardId.value = cardId
    }

    fun add(plan: InstallmentPlan) {
        viewModelScope.launch {
            runCatching {
                val id = plan.id.ifBlank { UUID.randomUUID().toString() }
                val saved = plan.copy(id = id, posted = 0)
                repository.insert(saved)
                settleActive()
            }
        }
    }

    fun update(plan: InstallmentPlan) {
        viewModelScope.launch {
            runCatching {
                // تعديل أي بند يعيد المعالجة من أول قسط
                repository.update(plan.copy(posted = 0))
                postedRepository.deleteByPlan(plan.id)
                settleActive()
            }
        }
    }

    fun deleteById(id: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteById(id)
                postedRepository.deleteByPlan(id)
            }
        }
    }

    fun postInstallment(plan: InstallmentPlan) {
        viewModelScope.launch {
            runCatching {
                val newPosted = (plan.posted + 1).coerceAtMost(plan.count.coerceAtLeast(1))
                repository.update(plan.copy(posted = newPosted))
                if (newPosted > plan.posted) {
                    val now = System.currentTimeMillis()
                    postedRepository.insert(
                        InstallmentPosted(
                            id = plan.id + "#" + newPosted,
                            planId = plan.id,
                            cardId = plan.cardId,
                            seq = newPosted,
                            amount = InstallmentEngine.amountAt(plan, newPosted - 1),
                            dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(now)),
                            stamp = now
                        )
                    )
                }
            }
        }
    }

    // ينزل كل الأقساط المستحقة للكارت المحدد (أو كل الكروت لو مفيش تحديد)
    private suspend fun settleActive() {
        val selected = _cardId.value
        val cardIds = if (!selected.isNullOrBlank()) {
            listOf(selected)
        } else {
            bankCardRepository.getAll().first().map { it.id }
        }
        if (cardIds.isEmpty()) return
        val dates = salaryDates.value
        for (cardId in cardIds) {
            val current = repository.getByCard(cardId).first()
            val due = InstallmentEngine.settle(current, dates, System.currentTimeMillis())
            due.forEach { plan ->
                runCatching {
                    repository.update(plan)
                    recordPosted(current.firstOrNull { it.id == plan.id }, plan)
                }
            }
        }
    }

    // يسجّل صفوف الأقساط المنزلة تلقائيًا في جدول installment_posted
    private suspend fun recordPosted(before: InstallmentPlan?, after: InstallmentPlan) {
        val from = before?.posted ?: 0
        val to = after.posted
        if (to <= from) return
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        for (seq in (from + 1)..to) {
            runCatching {
                postedRepository.insert(
                    InstallmentPosted(
                        id = after.id + "#" + seq,
                        planId = after.id,
                        cardId = after.cardId,
                        seq = seq,
                        amount = InstallmentEngine.amountAt(after, seq - 1),
                        dateTime = fmt.format(Date(now)),
                        stamp = now
                    )
                )
            }
        }
    }
}
