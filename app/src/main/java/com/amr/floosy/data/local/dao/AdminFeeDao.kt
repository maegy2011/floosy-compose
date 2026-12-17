package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.AdminFeeEntity

@Dao
interface AdminFeeDao {
    @Query("SELECT * FROM admin_fees WHERE cardId = :cardId")
    suspend fun get(cardId: String): AdminFeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AdminFeeEntity)

    @Query("DELETE FROM admin_fees WHERE cardId = :cardId")
    suspend fun delete(cardId: String)
}