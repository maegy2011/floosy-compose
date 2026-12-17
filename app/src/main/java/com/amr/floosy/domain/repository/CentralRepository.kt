package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import kotlinx.coroutines.flow.Flow

interface CentralCardRepository {
    fun getAll(): Flow<List<CentralCard>>
    suspend fun getById(id: String): CentralCard?
    suspend fun insert(card: CentralCard)
    suspend fun update(card: CentralCard)
    suspend fun deleteById(id: String)
}

interface CentralRuleRepository {
    fun getByCard(centralCardId: String): Flow<List<CentralRule>>
    suspend fun insert(rule: CentralRule)
    suspend fun deleteById(id: String)
}

interface CentralManualRepository {
    fun getByCard(centralCardId: String): Flow<List<CentralManual>>
    suspend fun insert(manual: CentralManual): Long
    suspend fun deleteById(id: Long)
}