package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.NearMissEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NearMissDao {
    @Query("SELECT * FROM near_miss ORDER BY stamp DESC")
    fun getAll(): Flow<List<NearMissEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NearMissEntity)

    @Query("DELETE FROM near_miss WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM near_miss")
    suspend fun deleteAll()
}
