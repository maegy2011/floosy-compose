package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.repository.OpeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** الرصيد الافتتاحي لنطاق واحد (كارت بنك أو central) — قراءة وحفظ ومسح. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CardOpeningViewModel @Inject constructor(
    private val repository: OpeningRepository
) : ViewModel() {

    private val scope = MutableStateFlow("")

    val opening: StateFlow<Opening?> = scope
        .flatMapLatest { s ->
            if (s.isEmpty()) flowOf(null) else repository.get(s)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun load(scope: String) {
        this.scope.value = scope
    }

    fun save(start: Long, balance: Double) {
        val s = scope.value
        if (s.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                repository.upsert(Opening(scope = s, start = start, balance = balance))
            }
        }
    }

    fun clear(scope: String) {
        if (scope.isEmpty()) return
        viewModelScope.launch { runCatching { repository.delete(scope) } }
    }
}
