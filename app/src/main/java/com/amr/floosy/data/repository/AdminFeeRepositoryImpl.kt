package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.AdminFeeDao
import com.amr.floosy.data.local.entity.AdminFeeEntity
import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.repository.AdminFeeRepository
import javax.inject.Inject

class AdminFeeRepositoryImpl @Inject constructor(
    private val dao: AdminFeeDao
) : AdminFeeRepository {
    override suspend fun get(cardId: String): AdminFee? = dao.get(cardId)?.toDomain()
    override suspend fun upsert(fee: AdminFee) = dao.upsert(fee.toEntity())
    override suspend fun delete(cardId: String) = dao.delete(cardId)
}

private fun AdminFeeEntity.toDomain() = AdminFee(cardId = cardId, amount = amount, mode = mode, history = history)
private fun AdminFee.toEntity() = AdminFeeEntity(cardId = cardId, amount = amount, mode = mode, history = history)