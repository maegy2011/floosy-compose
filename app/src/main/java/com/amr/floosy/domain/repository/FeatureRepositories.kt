package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.model.SmsRule
import kotlinx.coroutines.flow.Flow

interface SmsRuleRepository {
    fun getAll(): Flow<List<SmsRule>>
    fun getByCard(cardId: String): Flow<List<SmsRule>>
    suspend fun getByCardOnce(cardId: String): List<SmsRule>
    suspend fun insert(rule: SmsRule)
    suspend fun update(rule: SmsRule)
    suspend fun deleteById(id: String)
    suspend fun deleteByCard(cardId: String)
}

interface NearMissRepository {
    fun getAll(): Flow<List<NearMiss>>
    suspend fun insert(item: NearMiss)
    suspend fun deleteById(id: String)
    suspend fun clear()
}

interface BalanceAlertRepository {
    fun getAll(): Flow<List<BalanceAlert>>
    suspend fun insert(alert: BalanceAlert)
    suspend fun deleteById(id: String)
    suspend fun clear()
}

interface HomeTileRepository {
    fun getAll(): Flow<List<HomeTile>>
    suspend fun getAllOnce(): List<HomeTile>
    suspend fun insert(tile: HomeTile)
    suspend fun insertAll(tiles: List<HomeTile>)
    suspend fun update(tile: HomeTile)
    suspend fun deleteById(id: String)
}

interface OpeningRepository {
    fun get(scope: String): Flow<Opening?>
    suspend fun getOnce(scope: String): Opening?
    suspend fun upsert(opening: Opening)
    suspend fun delete(scope: String)
}

interface SmsIgnoreRepository {
    fun getAll(): Flow<List<SmsIgnore>>
    suspend fun insert(item: SmsIgnore)
    suspend fun clear()
}
