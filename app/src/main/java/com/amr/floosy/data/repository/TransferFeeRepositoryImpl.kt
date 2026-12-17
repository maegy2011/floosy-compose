package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.TransferFeeDao
import com.amr.floosy.data.local.entity.TransferFeeEntity
import com.amr.floosy.domain.model.TransferFee
import com.amr.floosy.domain.repository.TransferFeeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TransferFeeRepositoryImpl @Inject constructor(
    private val dao: TransferFeeDao
) : TransferFeeRepository {
    override fun getByBank(bankId: String): Flow<List<TransferFee>> = dao.getByBank(bankId).map { it.map(TransferFeeEntity::toDomain) }
    override suspend fun get(bankId: String, targetKey: String): TransferFee? = dao.get(bankId, targetKey)?.toDomain()
    override suspend fun upsert(fee: TransferFee) = dao.upsert(fee.toEntity())
    override suspend fun deleteByBank(bankId: String) = dao.deleteByBank(bankId)
}

private fun TransferFeeEntity.toDomain() = TransferFee(bankId = bankId, targetKey = targetKey, mode = mode, value = value)
private fun TransferFee.toEntity() = TransferFeeEntity(bankId = bankId, targetKey = targetKey, mode = mode, value = value)