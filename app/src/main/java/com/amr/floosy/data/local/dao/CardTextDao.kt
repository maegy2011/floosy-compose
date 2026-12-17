package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.CardTextEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardTextDao {
    @Query("SELECT * FROM card_texts")
    fun getAll(): Flow<List<CardTextEntity>>

    @Query("SELECT * FROM card_texts WHERE id = :id")
    suspend fun getOnce(id: String): CardTextEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: CardTextEntity)

    @Query("DELETE FROM card_texts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM card_texts")
    suspend fun deleteAll()
}
