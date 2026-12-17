package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.amr.floosy.data.local.entity.BankTileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankTileDao {
    @Query("SELECT * FROM bank_tiles")
    fun getAll(): Flow<List<BankTileEntity>>

    @Query("SELECT * FROM bank_tiles WHERE id = :id")
    fun observe(id: String): Flow<BankTileEntity?>

    @Query("SELECT * FROM bank_tiles WHERE id = :id")
    suspend fun get(id: String): BankTileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tile: BankTileEntity)

    @Query("DELETE FROM bank_tiles WHERE id = :id")
    suspend fun deleteById(id: String)
}
