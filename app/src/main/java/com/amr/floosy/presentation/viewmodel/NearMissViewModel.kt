package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.repository.NearMissRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NearMissViewModel @Inject constructor(
    private val repository: NearMissRepository
) : ViewModel() {

    val nearMisses: StateFlow<List<NearMiss>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    fun clearAll() {
        viewModelScope.launch { runCatching { repository.clear() } }
    }
}
