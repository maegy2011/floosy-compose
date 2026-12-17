package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.TransferFeeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferFeeDao {
    @Query("SELECT * FROM transfer_fees WHERE bankId = :bankId")
    fun getByBank(bankId: String): Flow<List<TransferFeeEntity>>

    @Query("SELECT * FROM transfer_fees WHERE bankId = :bankId AND targetKey = :targetKey")
    suspend fun get(bankId: String, targetKey: String): TransferFeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransferFeeEntity)

    @Query("DELETE FROM transfer_fees WHERE bankId = :bankId")
    suspend fun deleteByBank(bankId: String)
}