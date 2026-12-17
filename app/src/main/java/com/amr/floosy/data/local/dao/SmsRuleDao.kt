package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.SmsRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsRuleDao {
    @Query("SELECT * FROM sms_rules ORDER BY created DESC")
    fun getAll(): Flow<List<SmsRuleEntity>>

    @Query("SELECT * FROM sms_rules WHERE cardId = :cardId ORDER BY created DESC")
    fun getByCard(cardId: String): Flow<List<SmsRuleEntity>>

    @Query("SELECT * FROM sms_rules WHERE cardId = :cardId")
    suspend fun getByCardOnce(cardId: String): List<SmsRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: SmsRuleEntity)

    @Update
    suspend fun update(rule: SmsRuleEntity)

    @Query("DELETE FROM sms_rules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sms_rules WHERE cardId = :cardId")
    suspend fun deleteByCard(cardId: String)
}
