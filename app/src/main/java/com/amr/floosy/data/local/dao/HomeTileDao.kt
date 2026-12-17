package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.HomeTileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeTileDao {
    @Query("SELECT * FROM home_tiles ORDER BY position ASC")
    fun getAll(): Flow<List<HomeTileEntity>>

    @Query("SELECT * FROM home_tiles ORDER BY position ASC")
    suspend fun getAllOnce(): List<HomeTileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tile: HomeTileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tiles: List<HomeTileEntity>)

    @Update
    suspend fun update(tile: HomeTileEntity)

    @Query("DELETE FROM home_tiles WHERE id = :id")
    suspend fun deleteById(id: String)
}
