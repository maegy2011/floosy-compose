package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.VisaCard
import kotlinx.coroutines.flow.Flow

interface VisaCardRepository {
    fun getAll(): Flow<List<VisaCard>>
    suspend fun getById(id: String): VisaCard?
    suspend fun insert(card: VisaCard)
    suspend fun update(card: VisaCard)
    suspend fun delete(card: VisaCard)
    suspend fun deleteById(id: String)
}