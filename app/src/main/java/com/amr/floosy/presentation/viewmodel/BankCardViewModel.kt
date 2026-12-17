package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class BankCardViewModel @Inject constructor(
    private val repository: BankCardRepository,
    val movementRepository: BankMovementRepository
) : ViewModel() {

    val cards: StateFlow<List<BankCard>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<BankCard>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<BankCard>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<BankCard>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<BankCard>>)

    private val _selectedCard = MutableStateFlow<BankCard?>(null)
    val selectedCard: StateFlow<BankCard?> = _selectedCard.asStateFlow()

    fun selectCard(id: String) {
        viewModelScope.launch {
            _selectedCard.value = repository.getById(id)
        }
    }

    fun add(card: BankCard) {
        viewModelScope.launch { runCatching { repository.insert(card) } }
    }

    fun update(card: BankCard) {
        viewModelScope.launch { runCatching { repository.update(card) } }
    }

    fun delete(card: BankCard) {
        viewModelScope.launch { runCatching { repository.delete(card) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }
}