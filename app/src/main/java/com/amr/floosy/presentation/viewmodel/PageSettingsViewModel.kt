package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.OpeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة إعدادات الصفحة (نظير PageSettingsActivity): تجمع لون الصفحة وكروت البنك
 * المرتبطة بها والرصيد الافتتاحي لعرضها كمركز روابط مختصر.
 */
@HiltViewModel
class PageSettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val bankCardRepository: BankCardRepository,
    private val openingRepository: OpeningRepository,
) : ViewModel() {

    val pageColors: StateFlow<String> = appPreferences.pageColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _pageKey = MutableStateFlow("")
    val pageKey: StateFlow<String> = _pageKey.asStateFlow()

    private val _cards = MutableStateFlow<List<BankCard>>(emptyList())
    val cards: StateFlow<List<BankCard>> = _cards.asStateFlow()

    private val _opening = MutableStateFlow<Opening?>(null)
    val opening: StateFlow<Opening?> = _opening.asStateFlow()

    fun load(key: String) {
        _pageKey.value = key
        viewModelScope.launch {
            runCatching { openingRepository.getOnce(key) }
                .onSuccess { _opening.value = it }
            val all = runCatching { bankCardRepository.getAll().first() }
                .getOrDefault(emptyList())
            _cards.value = when (key) {
                "ahli" -> all.filter { it.bankId.isBlank() || it.bankId == "ahli" }
                "bank_cards" -> all
                else -> all.filter { it.bankId == key }
            }
        }
    }
}
