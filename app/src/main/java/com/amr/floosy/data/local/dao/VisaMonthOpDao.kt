package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.VisaMonthOpEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisaMonthOpDao {
    @Query("SELECT * FROM visa_month_ops")
    fun getAll(): Flow<List<VisaMonthOpEntity>>

    @Query("SELECT * FROM visa_month_ops WHERE cardId = :cardId ORDER BY stamp DESC")
    fun getByCard(cardId: String): Flow<List<VisaMonthOpEntity>>

    @Query("SELECT * FROM visa_month_ops WHERE cardId = :cardId AND monthKey = :monthKey ORDER BY stamp DESC")
    fun getByMonth(cardId: String, monthKey: String): Flow<List<VisaMonthOpEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<VisaMonthOpEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: VisaMonthOpEntity)

    @Query("DELETE FROM visa_month_ops WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM visa_month_ops WHERE cardId = :cardId")
    suspend fun deleteByCard(cardId: String)

    @Query("DELETE FROM visa_month_ops")
    suspend fun deleteAll()
}
