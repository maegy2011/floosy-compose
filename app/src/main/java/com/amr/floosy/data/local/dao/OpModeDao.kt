package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.OpModeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OpModeDao {
    @Query("SELECT * FROM op_modes")
    fun getAll(): Flow<List<OpModeEntity>>

    @Query("SELECT * FROM op_modes WHERE id = :id")
    suspend fun getOnce(id: String): OpModeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OpModeEntity)

    @Query("DELETE FROM op_modes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM op_modes")
    suspend fun deleteAll()
}
