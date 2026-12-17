package com.amr.floosy.presentation.viewmodel

import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tileRepository: HomeTileRepository,
    private val bankCardRepository: BankCardRepository,
    private val visaCardRepository: VisaCardRepository
) : ViewModel() {

    val tiles: StateFlow<List<HomeTile>> = tileRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bankCards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visaCards: StateFlow<List<VisaCard>> = visaCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        seedTilesIfNeeded()
    }

    private fun seedTilesIfNeeded() {
        viewModelScope.launch {
            runCatching {
                if (tileRepository.getAllOnce().isEmpty()) {
                    tileRepository.insertAll(defaultTiles())
                }
            }
        }
    }

    fun addTile(title: String, type: Int, refId: String = "") {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val current = tileRepository.getAllOnce()
                tileRepository.insert(
                    HomeTile(
                        id = "tile_" + java.util.UUID.randomUUID(),
                        type = type,
                        title = clean,
                        refId = refId,
                        position = current.size,
                        locked = false
                    )
                )
            }
        }
    }

    fun deleteTile(tile: HomeTile) {
        if (tile.locked) return
        viewModelScope.launch { runCatching { tileRepository.deleteById(tile.id) } }
    }

    companion object {
        const val TYPE_BANK = 0
        const val TYPE_REQUEST = 1
        const val TYPE_PHONE = 2

        fun defaultTiles(): List<HomeTile> = listOf(
            HomeTile(id = "fix_alahli", type = TYPE_BANK, title = "الأهلي", refId = "ahli", position = 0),
            HomeTile(id = "fix_central", type = TYPE_BANK, title = "البنك المركزي", refId = "central", position = 1),
            HomeTile(id = "fix_we", type = TYPE_PHONE, title = "WE", position = 2),
            HomeTile(id = "fix_etisalat", type = TYPE_PHONE, title = "Etisalat", position = 3),
            HomeTile(id = "fix_vodafone", type = TYPE_PHONE, title = "Vodafone", position = 4),
            HomeTile(id = "fix_request", type = TYPE_REQUEST, title = "ريكوست", position = 5, locked = true)
        )
    }
}
