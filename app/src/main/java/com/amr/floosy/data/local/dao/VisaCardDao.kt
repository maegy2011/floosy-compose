package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.VisaCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisaCardDao {
    @Query("SELECT * FROM visa_cards")
    fun getAll(): Flow<List<VisaCardEntity>>

    @Query("SELECT * FROM visa_cards WHERE id = :id")
    suspend fun getById(id: String): VisaCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: VisaCardEntity)

    @Update
    suspend fun update(card: VisaCardEntity)

    @Delete
    suspend fun delete(card: VisaCardEntity)

    @Query("DELETE FROM visa_cards WHERE id = :id")
    suspend fun deleteById(id: String)
}