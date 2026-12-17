package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.RuleTemplateEngine
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NearMissViewModel @Inject constructor(
    private val repository: NearMissRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository
) : ViewModel() {

    val nearMisses: StateFlow<List<NearMiss>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** كل القواعد مفهرسة بالمعرف لربط رسالة المراجعة بقاعدتها (نظير RulesCardStore.S.find). */
    val rulesById: StateFlow<Map<String, SmsRule>> = smsRuleRepository.getAll()
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /**
     * تعديل القاعدة المرتبطة برسالة المراجعة.
     * لو اتعدلت بنجاح تُشال الرسالة من المراجعة (نظير RulesCardEdit.pop مع after).
     */
    fun updateRule(rule: SmsRule, removeNearMissId: String? = null) {
        viewModelScope.launch {
            runCatching {
                smsRuleRepository.update(rule)
                if (removeNearMissId != null) repository.deleteById(removeNearMissId)
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    fun clearAll() {
        viewModelScope.launch { runCatching { repository.clear() } }
    }

    /** قبول الرسالة كقاعدة جديدة: حفظ القاعدة ثم إزالة الرسالة من المراجعة. */
    fun accept(item: NearMiss) {
        viewModelScope.launch {
            runCatching {
                smsRuleRepository.insert(
                    SmsRule(
                        id = UUID.randomUUID().toString(),
                        cardId = item.scope.ifBlank { "central" },
                        text = RuleTemplateEngine.autoTemplate(item.body),
                        kind = "خصم",
                        created = System.currentTimeMillis()
                    )
                )
                repository.deleteById(item.id)
            }
        }
    }

    /** تجاهل الرسالة: تسجيلها في قائمة التجاهل ثم إزالتها من المراجعة. */
    fun ignore(item: NearMiss) {
        viewModelScope.launch {
            runCatching {
                smsIgnoreRepository.insert(
                    SmsIgnore(
                        key = item.stamp.toString() + "_" + item.body.hashCode(),
                        stamp = item.stamp
                    )
                )
                repository.deleteById(item.id)
            }
        }
    }
}
