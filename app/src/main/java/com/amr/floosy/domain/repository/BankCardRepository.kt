package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import kotlinx.coroutines.flow.Flow

interface BankCardRepository {
    fun getAll(): Flow<List<BankCard>>
    suspend fun getById(id: String): BankCard?
    fun getByBank(bankId: String): Flow<List<BankCard>>
    suspend fun insert(card: BankCard)
    suspend fun update(card: BankCard)
    suspend fun delete(card: BankCard)
    suspend fun deleteById(id: String)
}

interface BankMovementRepository {
    fun getByCard(cardId: String): Flow<List<BankMovement>>
    suspend fun insert(movement: BankMovement): Long
    suspend fun update(movement: BankMovement)
    suspend fun delete(movement: BankMovement)
    suspend fun deleteByCard(cardId: String)
}