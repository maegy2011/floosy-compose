package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.RequestMinDao
import com.amr.floosy.data.local.entity.RequestMinEntity
import com.amr.floosy.domain.model.RequestMin
import com.amr.floosy.domain.repository.RequestMinRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RequestMinRepositoryImpl @Inject constructor(
    private val dao: RequestMinDao
) : RequestMinRepository {
    override fun get(): Flow<RequestMin?> = dao.get().map { it?.toDomain() }
    override suspend fun getOnce(): RequestMin? = dao.getOnce()?.toDomain()
    override suspend fun upsert(min: RequestMin) = dao.upsert(min.toEntity())
}

private fun RequestMinEntity.toDomain() = RequestMin(threshold = threshold, dismissed = dismissed, hasDismissed = hasDismissed, snoozedUntil = snoozedUntil)
private fun RequestMin.toEntity() = RequestMinEntity(id = 1, threshold = threshold, dismissed = dismissed, hasDismissed = hasDismissed, snoozedUntil = snoozedUntil)