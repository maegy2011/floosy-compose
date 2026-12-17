package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.BalanceAlertEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BalanceAlertDao {
    @Query("SELECT * FROM balance_alerts")
    fun getAll(): Flow<List<BalanceAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: BalanceAlertEntity)

    @Query("DELETE FROM balance_alerts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM balance_alerts")
    suspend fun deleteAll()
}
