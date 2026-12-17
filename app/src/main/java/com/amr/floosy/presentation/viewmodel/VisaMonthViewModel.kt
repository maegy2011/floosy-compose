package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.engine.VisaMonthEngine
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.model.VisaMonthOp
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TreeMap
import javax.inject.Inject

/**
 * كشف حساب الفيزا الشهري: يقرأ رسايل البطاقة عبر SmsReader ويجمّعها بالشهر
 * عبر VisaMonthEngine، ثم يحفظ العمليات في جدول visa_month_ops (استعادة
 * VisaMonthStore القديم) حتى تظل الأشهر الأقدم من حد الرسايل قابلة للعرض.
 * الصفوف المعروضة = الحي من الرسايل + المحفوظ في الجدول (بدون تكرار بالمعرّف).
 */
@HiltViewModel
class VisaMonthViewModel @Inject constructor(
    private val repository: VisaCardRepository,
    private val monthOpRepository: VisaMonthOpRepository,
    private val debtTemplateRepository: DebtTemplateRepository,
    private val openingRepository: OpeningRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _card = MutableStateFlow<VisaCard?>(null)
    val card: StateFlow<VisaCard?> = _card.asStateFlow()

    /** مفاتيح الأشهر المتاحة (yyyy-MM) مرتّبة تصاعديًا. */
    private val _months = MutableStateFlow<List<String>>(emptyList())
    val months: StateFlow<List<String>> = _months.asStateFlow()

    private val _selectedMonth = MutableStateFlow("")
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _rows = MutableStateFlow<List<VisaMonthEngine.VisaMonthRow>>(emptyList())
    val rows: StateFlow<List<VisaMonthEngine.VisaMonthRow>> = _rows.asStateFlow()

    /** كل صفوف البطاقة عبر كل الأشهر (خام بدون تجاوزات الشهر) — حي + محفوظ. */
    private val _allRows = MutableStateFlow<List<VisaMonthEngine.VisaMonthRow>>(emptyList())
    val allRows: StateFlow<List<VisaMonthEngine.VisaMonthRow>> = _allRows.asStateFlow()

    /** كل مفاتيح الأشهر الخام المتاحة (yyyy-MM) مرتّبة تصاعديًا. */
    private val _allMonths = MutableStateFlow<List<String>>(emptyList())
    val allMonths: StateFlow<List<String>> = _allMonths.asStateFlow()

    private val _summary = MutableStateFlow(VisaMonthEngine.MonthSummary())
    val summary: StateFlow<VisaMonthEngine.MonthSummary> = _summary.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** إشعار الفوترة (SmsCutoff.notice) لما تكون بداية الفترة مش متظبطة. */
    private val _notice = MutableStateFlow("")
    val notice: StateFlow<String> = _notice.asStateFlow()

    /**
     * مديونية كل شهر من رسايل المديونية (مفتاح yyyy-MM → قيمة سالبة) —
     * استعادة VisaMonthStore.debt / debtByMonth القديمة. فاضية لو مفيش قالب مديونية.
     */
    private val _debtByMonth = MutableStateFlow<Map<String, Double>>(emptyMap())
    val debtByMonth: StateFlow<Map<String, Double>> = _debtByMonth.asStateFlow()

    private var cardId: String = ""
    private var loaded: Boolean = false
    private var byMonth: Map<String, List<VisaMonthEngine.VisaMonthRow>> = emptyMap()

    /** صف حي مع مفتاح شهره. */
    private data class KeyedRow(val monthKey: String, val row: VisaMonthEngine.VisaMonthRow)

    /** صفوف الرسايل الحية مجمّعة بالشهر. */
    private var liveByMonth: Map<String, List<VisaMonthEngine.VisaMonthRow>> = emptyMap()

    /** العمليات المحفوظة في الجدول حسب المعرّف. */
    private var storedById: Map<String, KeyedRow> = emptyMap()

    /** مراقب جدول visa_month_ops للبطاقة الحالية. */
    private var storeJob: Job? = null

    /** تحميل كشف البطاقة مرة واحدة لكل cardId، أو إعادة تحميل عند force. */
    fun load(cardId: String, force: Boolean = false) {
        if (cardId.isBlank()) return
        if (!force && loaded && this.cardId == cardId) return
        val switched = this.cardId != cardId
        this.cardId = cardId
        if (switched) {
            liveByMonth = emptyMap()
            storedById = emptyMap()
            byMonth = emptyMap()
            _card.value = null
            _months.value = emptyList()
            _allMonths.value = emptyList()
            _allRows.value = emptyList()
            _selectedMonth.value = ""
            _rows.value = emptyList()
            _summary.value = VisaMonthEngine.MonthSummary()
            _debtByMonth.value = emptyMap()
            _error.value = null
            loaded = false
        }
        observeStore(cardId)
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            runCatching {
                val c = repository.getById(cardId)
                _card.value = c
                val account = c?.accountNo.orEmpty()
                val periodStart = c?.periodStart ?: 0L
                val openingStart = runCatching {
                    openingRepository.getOnce(cardId)?.start ?: 0L
                }.getOrDefault(0L)
                // حد البطاقة الموحد (SmsCutoff.card): الافتتاحي ثم الفوترة ثم 180 يوم،
                // والإشعار يظهر فقط لما يكونش فيه أي تاريخ متظبط (cardSet).
                _notice.value = if (SmsCutoff.cardSet(periodStart, openingStart)) "" else SmsCutoff.notice()
                val cutoff = SmsCutoff.card(periodStart = periodStart, openingStart = openingStart)
                val msgs = withContext(Dispatchers.IO) {
                    SmsReader.invalidate()
                    SmsReader.read(appContext, cutoff)
                }
                val entries = msgs.map { VisaMonthEngine.SmsEntry(it.addr, it.body, it.dt) }
                val grouped = VisaMonthEngine.groupByMonth(entries, account)
                liveByMonth = grouped
                // المديونية: نفس مصدر BankCardViewModel (رسايل من مدى أوسع + قالب الكارت)
                val template = debtTemplateFor(cardId)
                val debtMessages = withContext(Dispatchers.IO) {
                    SmsReader.read(appContext, SmsCutoff.ago()).map {
                        BankAhliEngine.MsgData(it.addr, it.body, it.dt)
                    }
                }
                val debtInfo = runCatching {
                    BankAhliEngine.latestDebt(debtMessages, template)
                }.getOrNull()
                _debtByMonth.value = debtInfo?.byMonth ?: emptyMap()
                // نحفظ الصفوف الحية في الجدول حتى تبقى الأشهر القديمة بعد انقطاع الرسايل
                persist(cardId, grouped)
                rebuild()
            }.onSuccess {
                loaded = true
            }.onFailure {
                loaded = false
                _error.value = it.message ?: "تعذر تحميل كشف الشهر"
                // نعرض المحفوظ إن وجد بدل ما نفضّي الشاشة
                if (storedById.isNotEmpty()) rebuild()
            }
            _loading.value = false
        }
    }

    /** إعادة القراءة من الرسايل (زر التحديث). */
    fun reload() {
        if (cardId.isNotBlank()) load(cardId, force = true)
    }

    /** قالب رسالة المديونية من الجدول، أو من التفضيلات القديمة dbt_<cardId> (نفس BankCardViewModel). */
    private suspend fun debtTemplateFor(cardId: String): String {
        val fromRepo = runCatching { debtTemplateRepository.getOnce(cardId)?.text }
            .getOrNull()
            .orEmpty()
        if (fromRepo.isNotBlank()) return fromRepo
        return runCatching {
            appContext.getSharedPreferences("dbt_$cardId", Context.MODE_PRIVATE)
                .getString("t", "") ?: ""
        }.getOrDefault("")
    }

    /** إعادة التحميل من الجدول المحفوظ فقط (بدون قراءة رسايل جديدة). */
    fun reloadFromStore() {
        if (cardId.isBlank()) return
        observeStore(cardId)
        rebuild()
    }

    fun selectMonth(key: String) {
        if (key == _selectedMonth.value) return
        if (key.isNotEmpty() && key !in byMonth) return
        selectMonthValue(key)
    }

    /** التنقل للشهر السابق (-1) أو التالي (+1) داخل قائمة الأشهر المتاحة. */
    fun shiftMonth(delta: Int) {
        val keys = _months.value
        if (keys.isEmpty()) return
        val idx = keys.indexOf(_selectedMonth.value)
        val next = if (idx < 0) keys.lastIndex else idx + delta
        if (next !in keys.indices) return
        selectMonthValue(keys[next])
    }

    private fun selectMonthValue(key: String) {
        _selectedMonth.value = key
        val list = byMonth[key].orEmpty()
        _rows.value = list
        _summary.value = VisaMonthEngine.summarize(key, list)
    }

    // ─── التخزين الدائم والدمج ───

    /** مراقبة عمليات البطاقة المحفوظة في الجدول؛ أي تغيير يعيد بناء العرض. */
    private fun observeStore(forCard: String) {
        storeJob?.cancel()
        storeJob = viewModelScope.launch {
            monthOpRepository.getByCard(forCard).collect { ops ->
                if (cardId != forCard) return@collect
                storedById = storedMap(ops)
                rebuild()
            }
        }
    }

    /** يحفظ الصفوف الحية في الجدول (معرّف ثابت = cardId + monthKey + stamp + type). */
    private suspend fun persist(
        forCard: String,
        grouped: Map<String, List<VisaMonthEngine.VisaMonthRow>>
    ) {
        val ops = ArrayList<VisaMonthOp>()
        for ((mk, list) in grouped) {
            for (row in list) ops.add(row.toOp(forCard, mk))
        }
        if (ops.isEmpty()) return
        runCatching {
            withContext(Dispatchers.IO) { monthOpRepository.insertAll(ops) }
        }
    }

    private fun VisaMonthEngine.VisaMonthRow.toOp(forCard: String, monthKey: String): VisaMonthOp =
        VisaMonthOp(
            id = VisaMonthEngine.rowEntityId(forCard, this),
            cardId = forCard,
            monthKey = monthKey,
            amount = amount,
            account = account,
            type = type,
            dateTime = dateTime,
            stamp = stamp,
            body = body,
            ruleId = "",
            sender = sender
        )

    private fun storedMap(ops: List<VisaMonthOp>): Map<String, KeyedRow> {
        val out = LinkedHashMap<String, KeyedRow>()
        for (op in ops) {
            val key = op.monthKey.ifBlank { VisaMonthEngine.monthKeyOf(op.stamp) }
            val parsed = VisaMonthEngine.parseRow(
                VisaMonthEngine.SmsEntry(op.sender, op.body, op.stamp)
            )
            val row = VisaMonthEngine.VisaMonthRow(
                amount = op.amount,
                type = op.type,
                account = op.account,
                merchant = parsed?.merchant.orEmpty(),
                dateTime = op.dateTime,
                stamp = op.stamp,
                sender = op.sender,
                body = op.body,
                currency = parsed?.currency.orEmpty()
            )
            out[op.id] = KeyedRow(key, row)
        }
        return out
    }

    /** دمج المحفوظ مع الحي (الحي له الأولوية عند نفس المعرّف) وإعادة بناء الحالة. */
    private fun rebuild() {
        if (cardId.isBlank()) return
        val merged = LinkedHashMap<String, KeyedRow>()
        for ((id, k) in storedById) merged[id] = k
        for ((mk, list) in liveByMonth) {
            for (row in list) {
                val id = VisaMonthEngine.rowEntityId(cardId, row)
                merged[id] = KeyedRow(mk, row)
            }
        }
        val tree = TreeMap<String, MutableList<VisaMonthEngine.VisaMonthRow>>()
        for ((_, k) in merged) {
            if (k.monthKey.isBlank()) continue
            tree.getOrPut(k.monthKey) { ArrayList() }.add(k.row)
        }
        val out = LinkedHashMap<String, List<VisaMonthEngine.VisaMonthRow>>()
        for ((k, v) in tree) out[k] = v.sortedByDescending { it.stamp }
        byMonth = out
        val keys = out.keys.toList()
        _months.value = keys
        _allMonths.value = keys
        _allRows.value = out.values.flatten().sortedByDescending { it.stamp }
        // نحافظ على الشهر المختار لو لسه موجود، وإلا آخر شهر متاح
        val keep = _selectedMonth.value.takeIf { it in keys } ?: keys.lastOrNull().orEmpty()
        selectMonthValue(keep)
    }
}
