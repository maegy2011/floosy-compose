package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.SmsIgnoreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsIgnoreDao {
    @Query("SELECT * FROM sms_ignores")
    fun getAll(): Flow<List<SmsIgnoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SmsIgnoreEntity)

    @Query("DELETE FROM sms_ignores")
    suspend fun deleteAll()
}
