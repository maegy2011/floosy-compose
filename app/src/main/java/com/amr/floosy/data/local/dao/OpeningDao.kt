package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.OpeningEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OpeningDao {
    @Query("SELECT * FROM openings WHERE scope = :scope")
    fun get(scope: String): Flow<OpeningEntity?>

    @Query("SELECT * FROM openings WHERE scope = :scope")
    suspend fun getOnce(scope: String): OpeningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(opening: OpeningEntity)

    @Query("DELETE FROM openings WHERE scope = :scope")
    suspend fun delete(scope: String)
}
