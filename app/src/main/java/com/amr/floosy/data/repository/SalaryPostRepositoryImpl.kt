package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.SalaryPostDao
import com.amr.floosy.data.local.entity.SalaryPostEntity
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.SalaryPostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SalaryPostRepositoryImpl @Inject constructor(
    private val dao: SalaryPostDao
) : SalaryPostRepository {
    override fun getAll(): Flow<List<SalaryPost>> = dao.getAll().map { it.map(SalaryPostEntity::toDomain) }
    override suspend fun insert(post: SalaryPost): Long = dao.insert(post.toEntity())
    override suspend fun update(post: SalaryPost) = dao.update(post.toEntity())
    override suspend fun deleteById(id: Long) = dao.deleteById(id)
}

private fun SalaryPostEntity.toDomain() = SalaryPost(id = id, amount = amount, dateTime = dateTime)
private fun SalaryPost.toEntity() = SalaryPostEntity(id = id, amount = amount, dateTime = dateTime)