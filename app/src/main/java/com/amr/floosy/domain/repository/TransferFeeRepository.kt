package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.TransferFee
import kotlinx.coroutines.flow.Flow

interface TransferFeeRepository {
    fun getByBank(bankId: String): Flow<List<TransferFee>>
    suspend fun get(bankId: String, targetKey: String): TransferFee?
    suspend fun upsert(fee: TransferFee)
    suspend fun deleteByBank(bankId: String)
}