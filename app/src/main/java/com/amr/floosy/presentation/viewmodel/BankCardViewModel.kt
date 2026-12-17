package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    /** إضافة حركة يدوية على الكارت بتاريخ ووقت الآن (توقيت الجهاز). */
    fun addMovement(card: BankCard?, cardId: String, amount: Double, purpose: String) {
        viewModelScope.launch {
            runCatching {
                movementRepository.insert(
                    BankMovement(
                        cardId = cardId,
                        amount = amount,
                        account = card?.accountNo ?: "",
                        type = "يدوي",
                        dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                        stamp = System.currentTimeMillis(),
                        purpose = purpose,
                    )
                )
            }
        }
    }
}

/** ملخص حركات كارت: العدد والمجموع وآخر تاريخ. */
data class MovementSummary(
    val count: Int = 0,
    val total: Double = 0.0,
    val lastDate: String = "",
)

/**
 * مصاريف الكارت لشاشة التفاصيل: المصاريف الإدارية ومصاريف التحويل لكل قاعدة رسائل.
 * مفتاح مصاريف التحويل = bankId لو الكارت مربوط ببنك، وإلا معرّف الكارت نفسه.
 */
@HiltViewModel
class BankFeesViewModel @Inject constructor(
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
) : ViewModel() {

    private val _adminFee = MutableStateFlow<AdminFee?>(null)
    val adminFee: StateFlow<AdminFee?> = _adminFee.asStateFlow()

    private val _rules = MutableStateFlow<List<SmsRule>>(emptyList())
    val rules: StateFlow<List<SmsRule>> = _rules.asStateFlow()

    private val _transferFees = MutableStateFlow<List<TransferFee>>(emptyList())
    val transferFees: StateFlow<List<TransferFee>> = _transferFees.asStateFlow()

    fun load(cardId: String, feeKey: String) {
        viewModelScope.launch {
            _adminFee.value = runCatching { adminFeeRepository.get(cardId) }.getOrNull()
            val cardRules = runCatching { smsRuleRepository.getByCardOnce(cardId) }.getOrDefault(emptyList())
            _rules.value = cardRules
            _transferFees.value = runCatching {
                transferFeeRepository.getByBank(feeKey).first()
            }.getOrDefault(emptyList())
        }
    }

    fun saveAdminFee(cardId: String, amount: Double, mode: Int) {
        viewModelScope.launch {
            val history = _adminFee.value?.history ?: ""
            val fee = AdminFee(cardId = cardId, amount = amount, mode = mode, history = history)
            runCatching { adminFeeRepository.upsert(fee) }
            _adminFee.value = runCatching { adminFeeRepository.get(cardId) }.getOrNull() ?: fee
        }
    }

    fun saveTransferFee(feeKey: String, targetKey: String, mode: Int, value: Double) {
        viewModelScope.launch {
            runCatching {
                transferFeeRepository.upsert(
                    TransferFee(bankId = feeKey, targetKey = targetKey, mode = mode, value = value)
                )
            }
            _transferFees.value = runCatching {
                transferFeeRepository.getByBank(feeKey).first()
            }.getOrDefault(emptyList())
        }
    }
}

/**
 * شاشة بنك الأهلي: الكروت مع أرصدتها وملخص حركاتها ومصاريفها الإدارية
 * ومصاريف التحويل لكل قاعدة — تجميع مباشر فوق المستودعات الموجودة.
 */
@HiltViewModel
class BankAhliViewModel @Inject constructor(
    private val bankCardRepository: BankCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
) : ViewModel() {

    val cards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _adminFees = MutableStateFlow<Map<String, AdminFee>>(emptyMap())
    val adminFees: StateFlow<Map<String, AdminFee>> = _adminFees.asStateFlow()

    private val _rules = MutableStateFlow<Map<String, List<SmsRule>>>(emptyMap())
    val rules: StateFlow<Map<String, List<SmsRule>>> = _rules.asStateFlow()

    private val _transferFees = MutableStateFlow<Map<String, List<TransferFee>>>(emptyMap())
    val transferFees: StateFlow<Map<String, List<TransferFee>>> = _transferFees.asStateFlow()

    private val _summaries = MutableStateFlow<Map<String, MovementSummary>>(emptyMap())
    val summaries: StateFlow<Map<String, MovementSummary>> = _summaries.asStateFlow()

    init {
        viewModelScope.launch {
            bankCardRepository.getAll().collectLatest { list -> reload(list) }
        }
    }

    private suspend fun reload(list: List<BankCard>) {
        val feeMap = mutableMapOf<String, AdminFee>()
        val rulesMap = mutableMapOf<String, List<SmsRule>>()
        val transferMap = mutableMapOf<String, List<TransferFee>>()
        val summaryMap = mutableMapOf<String, MovementSummary>()
        for (card in list) {
            feeMap[card.id] = runCatching { adminFeeRepository.get(card.id) }.getOrNull()
                ?: AdminFee(cardId = card.id)
            rulesMap[card.id] = runCatching { smsRuleRepository.getByCardOnce(card.id) }
                .getOrDefault(emptyList())
            transferMap[card.id] = runCatching {
                transferFeeRepository.getByBank(feeKeyOf(card)).first()
            }.getOrDefault(emptyList())
            val movements = runCatching { bankMovementRepository.getByCard(card.id).first() }
                .getOrDefault(emptyList())
            summaryMap[card.id] = MovementSummary(
                count = movements.size,
                total = movements.sumOf { it.amount },
                lastDate = movements.maxByOrNull { it.stamp }?.dateTime.orEmpty(),
            )
        }
        _adminFees.value = feeMap
        _rules.value = rulesMap
        _transferFees.value = transferMap
        _summaries.value = summaryMap
    }

    fun reloadNow() {
        viewModelScope.launch { reload(cards.value) }
    }

    /** حركات كارت واحد لعرضها عند فتح الكارت؛ كارت غير محدد = قائمة فارغة. */
    fun movementsFor(cardId: String?): Flow<List<BankMovement>> =
        if (cardId.isNullOrBlank()) flowOf(emptyList()) else bankMovementRepository.getByCard(cardId)

    fun saveAdminFee(cardId: String, amount: Double, mode: Int) {
        viewModelScope.launch {
            val history = _adminFees.value[cardId]?.history ?: ""
            runCatching {
                adminFeeRepository.upsert(
                    AdminFee(cardId = cardId, amount = amount, mode = mode, history = history)
                )
            }
            reload(cards.value)
        }
    }

    fun saveTransferFee(card: BankCard, targetKey: String, mode: Int, value: Double) {
        viewModelScope.launch {
            runCatching {
                transferFeeRepository.upsert(
                    TransferFee(bankId = feeKeyOf(card), targetKey = targetKey, mode = mode, value = value)
                )
            }
            reload(cards.value)
        }
    }

    companion object {
        fun feeKeyOf(card: BankCard): String =
            card.bankId.takeIf { it.isNotBlank() } ?: card.id
    }
}
