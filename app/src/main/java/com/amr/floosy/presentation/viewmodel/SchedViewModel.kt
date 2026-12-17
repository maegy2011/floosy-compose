package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.SchedItem
import com.amr.floosy.domain.repository.SchedItemRepository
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
class SchedViewModel @Inject constructor(
    private val repository: SchedItemRepository
) : ViewModel() {

    val items: StateFlow<List<SchedItem>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<SchedItem>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<SchedItem>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<SchedItem>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<SchedItem>>)

    val dueItems: StateFlow<List<SchedItem>> = repository.getAll()
        .map { list ->
            val now = java.time.LocalDateTime.now().toString()
            list.filter { it.enabled && it.dt.isNotBlank() && it.dt <= now }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(item: SchedItem) {
        viewModelScope.launch { runCatching { repository.insert(item) } }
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
}