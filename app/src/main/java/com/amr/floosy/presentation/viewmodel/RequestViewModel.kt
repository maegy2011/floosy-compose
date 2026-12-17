package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.RequestMin
import com.amr.floosy.domain.model.RequestTemplate
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class RequestViewModel @Inject constructor(
    private val templateRepository: RequestTemplateRepository,
    private val minRepository: RequestMinRepository
) : ViewModel() {

    val templates: StateFlow<List<RequestTemplate>> = templateRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templatesUiState: StateFlow<UiState<List<RequestTemplate>>> = templateRepository.getAll()
        .map { UiState.Success(it) as UiState<List<RequestTemplate>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<RequestTemplate>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<RequestTemplate>>)

    val min: StateFlow<RequestMin?> = minRepository.get()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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
}