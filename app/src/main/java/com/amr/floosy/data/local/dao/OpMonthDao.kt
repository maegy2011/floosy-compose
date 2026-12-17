package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.OpMonthEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OpMonthDao {
    @Query("SELECT * FROM op_months")
    fun getAll(): Flow<List<OpMonthEntity>>

    @Query("SELECT * FROM op_months WHERE id = :id")
    suspend fun getOnce(id: String): OpMonthEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OpMonthEntity)

    @Query("DELETE FROM op_months WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM op_months")
    suspend fun deleteAll()
}
