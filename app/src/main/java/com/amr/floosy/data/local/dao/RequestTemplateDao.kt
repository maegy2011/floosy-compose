package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.RequestTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestTemplateDao {
    @Query("SELECT * FROM request_templates")
    fun getAll(): Flow<List<RequestTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: RequestTemplateEntity): Long

    @Query("DELETE FROM request_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}