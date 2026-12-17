package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * حفظ حالة الفتح/الغلق لكل كارت — استعادة FoldState القديمة بنفس التخزين:
 * ملف SharedPreferences "floosy_ui" بمفتاح "fold_<id>"، افتراضيًا مغلق.
 * لا نلمس AppPreferences (مفاتيحها ثابتة) ولا نضيف مخزنًا جديدًا، فالنسخ
 * الاحتياطية القديمة اللي فيها مفاتيح fold_* تفضل متوافقة.
 */
@HiltViewModel
class FoldViewModel @Inject constructor(
    @ApplicationContext context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _open = MutableStateFlow(loadAll())
    val open: StateFlow<Map<String, Boolean>> = _open.asStateFlow()

    /** هل الكارت مفتوح؟ (الافتراضي مغلق، زي FoldState.isOpen). */
    fun isOpen(id: String): Boolean {
        if (id.isBlank()) return false
        return prefs.getBoolean(keyFor(id), false)
    }

    fun setOpen(id: String, open: Boolean) {
        if (id.isBlank()) return
        prefs.edit().putBoolean(keyFor(id), open).apply()
        _open.value = loadAll()
    }

    /** يقلب الحالة ويرجّع الجديدة. */
    fun toggle(id: String): Boolean {
        val next = !isOpen(id)
        setOpen(id, next)
        return next
    }

    private fun loadAll(): Map<String, Boolean> =
        prefs.all
            .filterKeys { it.startsWith(KEY_PREFIX) }
            .mapNotNull { (key, value) ->
                val id = key.removePrefix(KEY_PREFIX)
                if (id.isBlank() || value !is Boolean) null else id to value
            }
            .toMap()

    private fun keyFor(id: String): String = KEY_PREFIX + id

    companion object {
        const val PREFS_NAME = "floosy_ui"
        const val KEY_PREFIX = "fold_"
    }
}

/** حالة طي جاهزة للاستخدام في Compose: [open] + [toggle]. */
@Stable
class FoldUiState(
    val open: Boolean,
    private val onSet: (Boolean) -> Unit,
) {
    fun toggle() = onSet(!open)
    fun set(value: Boolean) = onSet(value)
}

/**
 * يقرأ حالة الطي المحفوظة لـ [id] ويربطها بـ [FoldViewModel].
 * الاستخدام: `val fold = rememberFoldState("card_$id"); if (fold.open) { ... }`.
 */
@Composable
fun rememberFoldState(
    id: String,
    viewModel: FoldViewModel = hiltViewModel(),
): FoldUiState {
    val openMap by viewModel.open.collectAsStateWithLifecycle()
    val open = openMap[id] ?: viewModel.isOpen(id)
    return remember(id, open) {
        FoldUiState(open) { value -> viewModel.setOpen(id, value) }
    }
}
