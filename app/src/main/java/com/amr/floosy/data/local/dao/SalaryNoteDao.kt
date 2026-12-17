package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.SalaryNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryNoteDao {
    @Query("SELECT * FROM salary_notes")
    fun getAll(): Flow<List<SalaryNoteEntity>>

    @Query("SELECT * FROM salary_notes WHERE key = :key")
    suspend fun getOnce(key: String): SalaryNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SalaryNoteEntity)

    @Query("DELETE FROM salary_notes WHERE key = :key")
    suspend fun deleteById(key: String)

    @Query("DELETE FROM salary_notes")
    suspend fun deleteAll()
}
