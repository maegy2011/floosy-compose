package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.RequestTemplateDao
import com.amr.floosy.data.local.entity.RequestTemplateEntity
import com.amr.floosy.domain.model.RequestTemplate
import com.amr.floosy.domain.repository.RequestTemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RequestTemplateRepositoryImpl @Inject constructor(
    private val dao: RequestTemplateDao
) : RequestTemplateRepository {
    override fun getAll(): Flow<List<RequestTemplate>> = dao.getAll().map { it.map(RequestTemplateEntity::toDomain) }
    override suspend fun insert(template: RequestTemplate): Long = dao.insert(template.toEntity())
    override suspend fun deleteById(id: Long) = dao.deleteById(id)
}

private fun RequestTemplateEntity.toDomain() = RequestTemplate(id = id, text = text)
private fun RequestTemplate.toEntity() = RequestTemplateEntity(id = id, text = text)