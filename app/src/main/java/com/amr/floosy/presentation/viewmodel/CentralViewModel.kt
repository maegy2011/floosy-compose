package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CentralViewModel @Inject constructor(
    private val cardRepository: CentralCardRepository,
    private val ruleRepository: CentralRuleRepository,
    private val manualRepository: CentralManualRepository,
    private val openingRepository: OpeningRepository,
    private val salaryRepository: SalaryPostRepository
) : ViewModel() {

    val cards: StateFlow<List<CentralCard>> = cardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<CentralCard>>> = cardRepository.getAll()
        .map { UiState.Success(it) as UiState<List<CentralCard>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<CentralCard>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<CentralCard>>)

    private val _selectedCardId = MutableStateFlow<String?>(null)
    val selectedCardId: StateFlow<String?> = _selectedCardId.asStateFlow()

    val selectedCard: StateFlow<CentralCard?> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(null) else cardRepository.getAll().map { list -> list.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val rules: StateFlow<List<CentralRule>> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else ruleRepository.getByCard(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val manuals: StateFlow<List<CentralManual>> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else manualRepository.getByCard(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balance: StateFlow<Double> = manuals.map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /** الرصيد الافتتاحي وتاريخ بدء الاحتساب — النطاق "central". */
    val opening: StateFlow<Opening?> = openingRepository.get(CentralEngine.OPENING_SCOPE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** سجلات المرتب (جدول المرتب) لحساب حالة الراتب لكل شهر. */
    val salaryPosts: StateFlow<List<SalaryPost>> = salaryRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCard(id: String) { _selectedCardId.value = id }

    fun addCard(card: CentralCard) {
        viewModelScope.launch { runCatching { cardRepository.insert(card) } }
    }

    fun updateCard(card: CentralCard) {
        viewModelScope.launch { runCatching { cardRepository.update(card) } }
    }

    fun deleteCard(id: String) {
        viewModelScope.launch {
            runCatching {
                cardRepository.deleteById(id)
                if (_selectedCardId.value == id) _selectedCardId.value = null
            }
        }
    }

    fun addRule(rule: CentralRule) {
        viewModelScope.launch { runCatching { ruleRepository.insert(rule) } }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch { runCatching { ruleRepository.deleteById(id) } }
    }

    fun addManual(manual: CentralManual) {
        viewModelScope.launch {
            runCatching {
                val saved = if (manual.stamp > 0L) manual else manual.copy(stamp = System.currentTimeMillis())
                manualRepository.insert(saved)
            }
        }
    }

    fun deleteManual(id: Long) {
        viewModelScope.launch { runCatching { manualRepository.deleteById(id) } }
    }

    suspend fun calculateBalance(cardId: String): Double {
        return manualRepository.getByCard(cardId).first().sumOf { it.amount }
    }

    // ─── الرصيد الافتتاحي (OpeningRepository، نطاق "central") ───

    fun saveOpeningBalance(balance: Double) {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = current?.start ?: 0L,
                        balance = balance
                    )
                )
            }
        }
    }

    fun saveOpeningStart(start: Long) {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = start,
                        balance = current?.balance ?: 0.0
                    )
                )
            }
        }
    }

    fun clearOpeningBalance() {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = current?.start ?: 0L,
                        balance = 0.0
                    )
                )
            }
        }
    }

    fun clearOpeningStart() {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = 0L,
                        balance = current?.balance ?: 0.0
                    )
                )
            }
        }
    }
}
