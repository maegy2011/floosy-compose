package com.amr.floosy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.amr.floosy.data.local.entity.BankCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankCardDao {
    @Query("SELECT * FROM bank_cards")
    fun getAll(): Flow<List<BankCardEntity>>

    @Query("SELECT * FROM bank_cards WHERE id = :id")
    suspend fun getById(id: String): BankCardEntity?

    @Query("SELECT * FROM bank_cards WHERE bankId = :bankId")
    fun getByBank(bankId: String): Flow<List<BankCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: BankCardEntity)

    @Update
    suspend fun update(card: BankCardEntity)

    @Delete
    suspend fun delete(card: BankCardEntity)

    @Query("DELETE FROM bank_cards WHERE id = :id")
    suspend fun deleteById(id: String)
}