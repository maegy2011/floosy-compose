package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.CentralCardDao
import com.amr.floosy.data.local.dao.CentralManualDao
import com.amr.floosy.data.local.dao.CentralRuleDao
import com.amr.floosy.data.local.entity.CentralCardEntity
import com.amr.floosy.data.local.entity.CentralManualEntity
import com.amr.floosy.data.local.entity.CentralRuleEntity
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CentralCardRepositoryImpl @Inject constructor(
    private val dao: CentralCardDao
) : CentralCardRepository {
    override fun getAll(): Flow<List<CentralCard>> = dao.getAll().map { it.map(CentralCardEntity::toDomain) }
    override suspend fun getById(id: String): CentralCard? = dao.getById(id)?.toDomain()
    override suspend fun insert(card: CentralCard) = dao.insert(card.toEntity())
    override suspend fun update(card: CentralCard) = dao.update(card.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

class CentralRuleRepositoryImpl @Inject constructor(
    private val dao: CentralRuleDao
) : CentralRuleRepository {
    override fun getByCard(centralCardId: String): Flow<List<CentralRule>> = dao.getByCard(centralCardId).map { it.map(CentralRuleEntity::toDomain) }
    override suspend fun insert(rule: CentralRule) = dao.insert(rule.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

class CentralManualRepositoryImpl @Inject constructor(
    private val dao: CentralManualDao
) : CentralManualRepository {
    override fun getByCard(centralCardId: String): Flow<List<CentralManual>> = dao.getByCard(centralCardId).map { it.map(CentralManualEntity::toDomain) }
    override suspend fun insert(manual: CentralManual): Long = dao.insert(manual.toEntity())
    override suspend fun deleteById(id: Long) = dao.deleteById(id)
}

private fun CentralCardEntity.toDomain() = CentralCard(id = id, name = name)
private fun CentralCard.toEntity() = CentralCardEntity(id = id, name = name)

private fun CentralRuleEntity.toDomain() = CentralRule(id = id, centralCardId = centralCardId, text = text, kind = kind)
private fun CentralRule.toEntity() = CentralRuleEntity(id = id, centralCardId = centralCardId, text = text, kind = kind)

private fun CentralManualEntity.toDomain() = CentralManual(id = id, centralCardId = centralCardId, amount = amount, dateTime = dateTime, stamp = stamp, purpose = purpose)
private fun CentralManual.toEntity() = CentralManualEntity(id = id, centralCardId = centralCardId, amount = amount, dateTime = dateTime, stamp = stamp, purpose = purpose)