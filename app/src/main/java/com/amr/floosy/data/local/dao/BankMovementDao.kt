package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.BankMovementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankMovementDao {
    @Query("SELECT * FROM bank_movements WHERE cardId = :cardId ORDER BY stamp")
    fun getByCard(cardId: String): Flow<List<BankMovementEntity>>

    @Insert
    suspend fun insert(movement: BankMovementEntity): Long

    @Update
    suspend fun update(movement: BankMovementEntity)

    @Delete
    suspend fun delete(movement: BankMovementEntity)

    @Query("DELETE FROM bank_movements WHERE cardId = :cardId")
    suspend fun deleteByCard(cardId: String)
}