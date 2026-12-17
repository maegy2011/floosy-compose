package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.CentralRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CentralRuleDao {
    @Query("SELECT * FROM central_rules WHERE centralCardId = :centralCardId")
    fun getByCard(centralCardId: String): Flow<List<CentralRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: CentralRuleEntity)

    @Query("DELETE FROM central_rules WHERE id = :id")
    suspend fun deleteById(id: String)
}