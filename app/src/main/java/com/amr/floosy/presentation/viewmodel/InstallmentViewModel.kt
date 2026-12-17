package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class InstallmentViewModel @Inject constructor(
    private val repository: InstallmentPlanRepository
) : ViewModel() {

    private val _cardId = MutableStateFlow<String?>(null)
    val selectedCardId: StateFlow<String?> = _cardId.asStateFlow()

    val plans: StateFlow<List<InstallmentPlan>> = _cardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else repository.getByCard(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<InstallmentPlan>>> = _cardId.flatMapLatest { id ->
        val source = if (id.isNullOrBlank()) flowOf(emptyList()) else repository.getByCard(id)
        source.map { UiState.Success(it) as UiState<List<InstallmentPlan>> }.catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<InstallmentPlan>>) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<InstallmentPlan>>)

    fun selectCard(cardId: String) { _cardId.value = cardId }

    fun add(plan: InstallmentPlan) {
        viewModelScope.launch { runCatching { repository.insert(plan) } }
    }

    fun update(plan: InstallmentPlan) {
        viewModelScope.launch { runCatching { repository.update(plan) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    fun postInstallment(plan: InstallmentPlan) {
        viewModelScope.launch {
            runCatching {
                val posted = (plan.posted + 1).coerceAtMost(plan.count.coerceAtLeast(1))
                repository.update(plan.copy(posted = posted))
            }
        }
    }
}