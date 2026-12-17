package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.DebtTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtTemplateDao {
    @Query("SELECT * FROM debt_templates")
    fun getAll(): Flow<List<DebtTemplateEntity>>

    @Query("SELECT * FROM debt_templates WHERE cardId = :cardId")
    suspend fun getOnce(cardId: String): DebtTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: DebtTemplateEntity)

    @Query("DELETE FROM debt_templates WHERE cardId = :cardId")
    suspend fun deleteById(cardId: String)

    @Query("DELETE FROM debt_templates")
    suspend fun deleteAll()
}
