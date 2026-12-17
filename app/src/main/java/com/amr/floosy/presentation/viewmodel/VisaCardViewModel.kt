package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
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
class VisaCardViewModel @Inject constructor(
    private val repository: VisaCardRepository
) : ViewModel() {

    val cards: StateFlow<List<VisaCard>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<VisaCard>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<VisaCard>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<VisaCard>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<VisaCard>>)

    private val _selectedCard = MutableStateFlow<VisaCard?>(null)
    val selectedCard: StateFlow<VisaCard?> = _selectedCard.asStateFlow()

    fun selectCard(id: String) {
        viewModelScope.launch { _selectedCard.value = repository.getById(id) }
    }

    private val _selectedImage = MutableStateFlow("")
    val selectedImage: StateFlow<String> = _selectedImage.asStateFlow()

    fun selectImage(image: String) { _selectedImage.value = image }

    fun add(card: VisaCard) {
        viewModelScope.launch { runCatching { repository.insert(card) } }
    }

    fun update(card: VisaCard) {
        viewModelScope.launch { runCatching { repository.update(card) } }
    }

    fun delete(card: VisaCard) {
        viewModelScope.launch { runCatching { repository.delete(card) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }
}