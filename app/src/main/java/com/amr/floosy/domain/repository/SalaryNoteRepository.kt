package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.SalaryNote
import kotlinx.coroutines.flow.Flow

interface SalaryNoteRepository {
    fun getAll(): Flow<List<SalaryNote>>
    suspend fun getOnce(key: String): SalaryNote?
    suspend fun upsert(item: SalaryNote)
    suspend fun deleteById(key: String)
    suspend fun clear()
}
