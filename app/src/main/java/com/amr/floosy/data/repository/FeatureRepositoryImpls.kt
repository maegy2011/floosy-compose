package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.BalanceAlertDao
import com.amr.floosy.data.local.dao.HomeTileDao
import com.amr.floosy.data.local.dao.NearMissDao
import com.amr.floosy.data.local.dao.OpeningDao
import com.amr.floosy.data.local.dao.SmsIgnoreDao
import com.amr.floosy.data.local.dao.SmsRuleDao
import com.amr.floosy.data.local.entity.BalanceAlertEntity
import com.amr.floosy.data.local.entity.HomeTileEntity
import com.amr.floosy.data.local.entity.NearMissEntity
import com.amr.floosy.data.local.entity.OpeningEntity
import com.amr.floosy.data.local.entity.SmsIgnoreEntity
import com.amr.floosy.data.local.entity.SmsRuleEntity
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SmsRuleRepositoryImpl @Inject constructor(
    private val dao: SmsRuleDao
) : SmsRuleRepository {
    override fun getAll(): Flow<List<SmsRule>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override fun getByCard(cardId: String): Flow<List<SmsRule>> = dao.getByCard(cardId).map { l -> l.map { it.toModel() } }
    override suspend fun getByCardOnce(cardId: String): List<SmsRule> = dao.getByCardOnce(cardId).map { it.toModel() }
    override suspend fun insert(rule: SmsRule) = dao.insert(rule.toEntity())
    override suspend fun update(rule: SmsRule) = dao.update(rule.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun deleteByCard(cardId: String) = dao.deleteByCard(cardId)
}

class NearMissRepositoryImpl @Inject constructor(
    private val dao: NearMissDao
) : NearMissRepository {
    override fun getAll(): Flow<List<NearMiss>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun insert(item: NearMiss) = dao.insert(item.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

class BalanceAlertRepositoryImpl @Inject constructor(
    private val dao: BalanceAlertDao
) : BalanceAlertRepository {
    override fun getAll(): Flow<List<BalanceAlert>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun insert(alert: BalanceAlert) = dao.insert(alert.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

class HomeTileRepositoryImpl @Inject constructor(
    private val dao: HomeTileDao
) : HomeTileRepository {
    override fun getAll(): Flow<List<HomeTile>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun getAllOnce(): List<HomeTile> = dao.getAllOnce().map { it.toModel() }
    override suspend fun insert(tile: HomeTile) = dao.insert(tile.toEntity())
    override suspend fun insertAll(tiles: List<HomeTile>) = dao.insertAll(tiles.map { it.toEntity() })
    override suspend fun update(tile: HomeTile) = dao.update(tile.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

class OpeningRepositoryImpl @Inject constructor(
    private val dao: OpeningDao
) : OpeningRepository {
    override fun get(scope: String): Flow<Opening?> = dao.get(scope).map { it?.toModel() }
    override suspend fun getOnce(scope: String): Opening? = dao.getOnce(scope)?.toModel()
    override suspend fun upsert(opening: Opening) = dao.upsert(opening.toEntity())
    override suspend fun delete(scope: String) = dao.delete(scope)
}

class SmsIgnoreRepositoryImpl @Inject constructor(
    private val dao: SmsIgnoreDao
) : SmsIgnoreRepository {
    override fun getAll(): Flow<List<SmsIgnore>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun insert(item: SmsIgnore) = dao.insert(item.toEntity())
    override suspend fun clear() = dao.deleteAll()
}

private fun SmsRuleEntity.toModel() = SmsRule(id, cardId, text, kind, created)
private fun SmsRule.toEntity() = SmsRuleEntity(id, cardId, text, kind, created)
private fun NearMissEntity.toModel() = NearMiss(id, scope, ruleId, body, stamp)
private fun NearMiss.toEntity() = NearMissEntity(id, scope, ruleId, body, stamp)
private fun BalanceAlertEntity.toModel() = BalanceAlert(id, bank, account, amount)
private fun BalanceAlert.toEntity() = BalanceAlertEntity(id, bank, account, amount)
private fun HomeTileEntity.toModel() = HomeTile(id, type, title, refId, iconPath, iconRes, position, locked)
private fun HomeTile.toEntity() = HomeTileEntity(id, type, title, refId, iconPath, iconRes, position, locked)
private fun OpeningEntity.toModel() = Opening(scope, start, balance)
private fun Opening.toEntity() = OpeningEntity(scope, start, balance)
private fun SmsIgnoreEntity.toModel() = SmsIgnore(key, stamp)
private fun SmsIgnore.toEntity() = SmsIgnoreEntity(key, stamp)
