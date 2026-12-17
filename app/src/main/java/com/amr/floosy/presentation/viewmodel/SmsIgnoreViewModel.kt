package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SmsIgnoreViewModel @Inject constructor(
    private val repository: SmsIgnoreRepository
) : ViewModel() {

    val ignores: StateFlow<List<SmsIgnore>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearAll() {
        viewModelScope.launch { runCatching { repository.clear() } }
    }
}
