package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.SchedItemDao
import com.amr.floosy.data.local.entity.SchedItemEntity
import com.amr.floosy.domain.model.SchedItem
import com.amr.floosy.domain.repository.SchedItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SchedItemRepositoryImpl @Inject constructor(
    private val dao: SchedItemDao
) : SchedItemRepository {
    override fun getAll(): Flow<List<SchedItem>> = dao.getAll().map { it.map(SchedItemEntity::toDomain) }
    override suspend fun getById(id: String): SchedItem? = dao.getById(id)?.toDomain()
    override suspend fun insert(item: SchedItem) = dao.insert(item.toEntity())
    override suspend fun update(item: SchedItem) = dao.update(item.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

private fun SchedItemEntity.toDomain() = SchedItem(id = id, text = text, mode = mode, dt = dt, repeat = repeat, enabled = enabled)
private fun SchedItem.toEntity() = SchedItemEntity(id = id, text = text, mode = mode, dt = dt, repeat = repeat, enabled = enabled)