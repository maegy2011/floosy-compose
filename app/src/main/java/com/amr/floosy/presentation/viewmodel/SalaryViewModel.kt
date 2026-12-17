package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.SalaryPostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class SalaryViewModel @Inject constructor(
    private val repository: SalaryPostRepository
) : ViewModel() {

    val posts: StateFlow<List<SalaryPost>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<SalaryPost>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<SalaryPost>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<SalaryPost>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<SalaryPost>>)

    fun addOrUpdate(post: SalaryPost) {
        viewModelScope.launch {
            runCatching {
                if (post.id == 0L) repository.insert(post) else repository.update(post)
            }
        }
    }

    fun deleteMonth(month: String) {
        viewModelScope.launch {
            runCatching {
                val current = repository.getAll().first()
                current.filter { it.dateTime.contains(month) }.forEach { repository.deleteById(it.id) }
            }
        }
    }

    fun deleteById(id: Long) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }
}