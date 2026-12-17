package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.CentralCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CentralCardDao {
    @Query("SELECT * FROM central_cards")
    fun getAll(): Flow<List<CentralCardEntity>>

    @Query("SELECT * FROM central_cards WHERE id = :id")
    suspend fun getById(id: String): CentralCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CentralCardEntity)

    @Update
    suspend fun update(card: CentralCardEntity)

    @Query("DELETE FROM central_cards WHERE id = :id")
    suspend fun deleteById(id: String)
}