package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.SalaryPost
import kotlinx.coroutines.flow.Flow

interface SalaryPostRepository {
    fun getAll(): Flow<List<SalaryPost>>
    suspend fun insert(post: SalaryPost): Long
    suspend fun update(post: SalaryPost)
    suspend fun deleteById(id: Long)
}