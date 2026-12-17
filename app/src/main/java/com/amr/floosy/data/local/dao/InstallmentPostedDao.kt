package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.InstallmentPostedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InstallmentPostedDao {
    @Query("SELECT * FROM installment_posted")
    fun getAll(): Flow<List<InstallmentPostedEntity>>

    @Query("SELECT * FROM installment_posted WHERE planId = :planId ORDER BY seq ASC")
    fun getByPlan(planId: String): Flow<List<InstallmentPostedEntity>>

    @Query("SELECT * FROM installment_posted WHERE cardId = :cardId")
    suspend fun getByCardOnce(cardId: String): List<InstallmentPostedEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: InstallmentPostedEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<InstallmentPostedEntity>)

    @Query("DELETE FROM installment_posted WHERE planId = :planId")
    suspend fun deleteByPlan(planId: String)

    @Query("DELETE FROM installment_posted WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM installment_posted")
    suspend fun deleteAll()
}
