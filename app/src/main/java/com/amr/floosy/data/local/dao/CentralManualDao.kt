package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.CentralManualEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CentralManualDao {
    @Query("SELECT * FROM central_manuals WHERE centralCardId = :centralCardId")
    fun getByCard(centralCardId: String): Flow<List<CentralManualEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(manual: CentralManualEntity): Long

    @Query("DELETE FROM central_manuals WHERE id = :id")
    suspend fun deleteById(id: Long)
}