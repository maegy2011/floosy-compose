package com.amr.floosy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.SalaryPostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/** صف شهر في جدول المرتب: الشهر + إجماليه + سجلاته. */
data class SalaryMonth(
    val year: Int,
    val month: Int,
    val label: String,
    val total: Double,
    val posts: List<SalaryPost>
)

@HiltViewModel
class SalaryViewModel @Inject constructor(
    private val repository: SalaryPostRepository
) : ViewModel() {

    val posts: StateFlow<List<SalaryPost>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** الشهور المجمعة من dateTime مع إجمالي كل شهر (الأحدث أولاً). */
    val months: StateFlow<List<SalaryMonth>> = posts
        .map { groupByMonth(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<SalaryPost>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<SalaryPost>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<SalaryPost>>) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            UiState.Loading as UiState<List<SalaryPost>>
        )

    fun addOrUpdate(post: SalaryPost) {
        viewModelScope.launch {
            runCatching {
                if (post.id == 0L) repository.insert(post) else repository.update(post)
            }
        }
    }

    fun deleteMonth(month: String) {
        viewModelScope.launch {
            runCatching {
                val current = repository.getAll().first()
                current.filter { it.dateTime.contains(month) }.forEach { repository.deleteById(it.id) }
            }
        }
    }

    /** حذف كل سجلات شهر معيّن (سنة + شهر بصفر-الأساس). */
    fun deleteMonthOfYear(year: Int, month: Int) {
        viewModelScope.launch {
            runCatching {
                val current = repository.getAll().first()
                current.filter { belongsToMonth(it, year, month) }
                    .forEach { repository.deleteById(it.id) }
            }
        }
    }

    fun deleteById(id: Long) {
        viewModelScope.launch { runCatching { repository.deleteById(id) } }
    }

    private fun belongsToMonth(post: SalaryPost, year: Int, month: Int): Boolean {
        val t = InstallmentEngine.parseDate(post.dateTime)
        if (t <= 0L) return false
        val cal = Calendar.getInstance()
        cal.timeInMillis = t
        return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
    }

    private fun groupByMonth(all: List<SalaryPost>): List<SalaryMonth> {
        val grouped = LinkedHashMap<Int, MutableList<SalaryPost>>()
        for (post in all) {
            val t = InstallmentEngine.parseDate(post.dateTime)
            if (t <= 0L) continue
            val cal = Calendar.getInstance()
            cal.timeInMillis = t
            val key = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
            grouped.getOrPut(key) { mutableListOf() }.add(post)
        }
        return grouped.entries
            .map { (key, list) ->
                val year = key / 12
                val month = key % 12
                SalaryMonth(
                    year = year,
                    month = month,
                    label = "${InstallmentEngine.monthLabel(month)} $year",
                    total = list.sumOf { it.amount },
                    posts = list.sortedBy { InstallmentEngine.parseDate(it.dateTime) }
                )
            }
            .sortedWith(compareByDescending<SalaryMonth> { it.year }.thenByDescending { it.month })
    }
}
