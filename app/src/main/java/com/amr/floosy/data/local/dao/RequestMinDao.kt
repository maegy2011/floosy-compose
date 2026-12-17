package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.RequestMinEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestMinDao {
    @Query("SELECT * FROM request_min WHERE id = 1")
    fun get(): Flow<RequestMinEntity?>

    @Query("SELECT * FROM request_min WHERE id = 1")
    suspend fun getOnce(): RequestMinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RequestMinEntity)
}