package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.SchedItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SchedItemDao {
    @Query("SELECT * FROM sched_items")
    fun getAll(): Flow<List<SchedItemEntity>>

    @Query("SELECT * FROM sched_items WHERE id = :id")
    suspend fun getById(id: String): SchedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SchedItemEntity)

    @Update
    suspend fun update(item: SchedItemEntity)

    @Query("DELETE FROM sched_items WHERE id = :id")
    suspend fun deleteById(id: String)
}