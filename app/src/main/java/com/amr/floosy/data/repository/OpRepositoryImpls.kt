package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.OpModeDao
import com.amr.floosy.data.local.dao.OpMonthDao
import com.amr.floosy.data.local.entity.OpModeEntity
import com.amr.floosy.data.local.entity.OpMonthEntity
import com.amr.floosy.domain.model.OpMode
import com.amr.floosy.domain.model.OpMonth
import com.amr.floosy.domain.repository.OpModeRepository
import com.amr.floosy.domain.repository.OpMonthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class OpModeRepositoryImpl @Inject constructor(
    private val dao: OpModeDao
) : OpModeRepository {
    override fun getAll(): Flow<List<OpMode>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun getOnce(id: String): OpMode? = dao.getOnce(id)?.toModel()
    override suspend fun upsert(item: OpMode) = dao.upsert(item.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

class OpMonthRepositoryImpl @Inject constructor(
    private val dao: OpMonthDao
) : OpMonthRepository {
    override fun getAll(): Flow<List<OpMonth>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun getOnce(id: String): OpMonth? = dao.getOnce(id)?.toModel()
    override suspend fun upsert(item: OpMonth) = dao.upsert(item.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

private fun OpModeEntity.toModel() = OpMode(id, bank, opKey, mode)
private fun OpMode.toEntity() = OpModeEntity(id, bank, opKey, mode)
private fun OpMonthEntity.toModel() = OpMonth(id, cardId, opKey, month)
private fun OpMonth.toEntity() = OpMonthEntity(id, cardId, opKey, month)
