package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BalanceAlertViewModel @Inject constructor(
    private val repository: BalanceAlertRepository,
    private val bankCardRepository: BankCardRepository,
) : ViewModel() {

    val alerts: StateFlow<List<BalanceAlert>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** بطاقات البنوك للمستخدم: مصدر منتقي البنك ورقم الحساب. */
    val cards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** يحفظ التنبيه كما هو: المبلغ الموجب = تنبيه عند النزول، السالب = عند الارتفاع. */
    fun add(bank: String, account: String, amount: Double) {
        viewModelScope.launch {
            runCatching {
                repository.insert(
                    BalanceAlert(
                        id = "ba" + UUID.randomUUID().toString().replace("-", ""),
                        bank = bank.trim(),
                        account = account.trim(),
                        amount = amount
                    )
                )
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }
}
