package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.SmsRuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SmsRulesViewModel @Inject constructor(
    private val repository: SmsRuleRepository
) : ViewModel() {

    private val cardId = MutableStateFlow("")

    val rules: StateFlow<List<SmsRule>> = cardId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(emptyList()) else repository.getByCard(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCard(cardId: String) {
        this.cardId.value = cardId
    }

    fun add(text: String, kind: String) {
        val id = cardId.value
        val clean = text.trim()
        if (id.isEmpty() || clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                repository.insert(
                    SmsRule(
                        id = "r" + UUID.randomUUID().toString().replace("-", ""),
                        cardId = id,
                        text = clean,
                        kind = kind.ifBlank { "خصم" },
                        created = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun update(rule: SmsRule) {
        viewModelScope.launch { runCatching { repository.update(rule) } }
    }

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }
}
