package com.amr.floosy.presentation.viewmodel

import android.content.Context
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class VisaCardViewModel @Inject constructor(
    private val repository: VisaCardRepository,
    private val movementRepository: BankMovementRepository? = null,
    private val smsRuleRepository: SmsRuleRepository? = null,
    private val adminFeeRepository: AdminFeeRepository? = null,
    private val transferFeeRepository: TransferFeeRepository? = null,
    private val openingRepository: OpeningRepository? = null,
    private val installmentPlanRepository: InstallmentPlanRepository? = null,
    private val installmentPostedRepository: InstallmentPostedRepository? = null,
    private val visaMonthOpRepository: VisaMonthOpRepository? = null,
    private val debtTemplateRepository: DebtTemplateRepository? = null,
    @ApplicationContext private val appContext: Context? = null,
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
        viewModelScope.launch { runCatching { cascadeDelete(card) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch {
            runCatching {
                val card = repository.getById(id)
                if (card != null) cascadeDelete(card) else repository.deleteById(id)
            }
        }
    }

    /** حذف كارت الفيزا وكل ما يتبعه (نظير BankCardsStore.delete القديمة). */
    private suspend fun cascadeDelete(card: VisaCard) {
        val id = card.id
        runCatching { movementRepository?.deleteByCard(id) }
        runCatching { smsRuleRepository?.deleteByCard(id) }
        runCatching { adminFeeRepository?.delete(id) }
        val feeKey = card.bankId.takeIf { it.isNotBlank() } ?: id
        runCatching { transferFeeRepository?.deleteByBank(feeKey) }
        runCatching { openingRepository?.delete(id) }
        for (owner in listOf("A_$id", id)) {
            val plans = runCatching {
                installmentPlanRepository?.getByCard(owner)?.first()
            }.getOrNull().orEmpty()
            for (plan in plans) {
                runCatching { installmentPostedRepository?.deleteByPlan(plan.id) }
                runCatching { installmentPlanRepository?.deleteById(plan.id) }
            }
        }
        runCatching { visaMonthOpRepository?.deleteByCard(id) }
        runCatching { debtTemplateRepository?.deleteById(id) }
        runCatching { deleteImageFile(card.image) }
        runCatching {
            appContext?.getSharedPreferences("dbt_$id", Context.MODE_PRIVATE)
                ?.edit()?.clear()?.apply()
        }
        repository.delete(card)
    }

    /** حذف صورة الكارت من filesDir أو مسار مطلق. */
    private fun deleteImageFile(path: String) {
        val ctx = appContext ?: return
        val raw = path.trim()
        if (raw.isEmpty() || !raw.contains('.')) return
        try {
            val f = if (raw.startsWith("/")) File(raw) else File(ctx.filesDir, raw)
            if (f.exists() && f.isFile) f.delete()
        } catch (_: Exception) {
            // مسار غير قابل للقراءة؛ تجاهله آمن
        }
    }
}