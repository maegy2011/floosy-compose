package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.SalaryPostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryPostDao {
    @Query("SELECT * FROM salary_posts")
    fun getAll(): Flow<List<SalaryPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(post: SalaryPostEntity): Long

    @Update
    suspend fun update(post: SalaryPostEntity)

    @Query("DELETE FROM salary_posts WHERE id = :id")
    suspend fun deleteById(id: Long)
}