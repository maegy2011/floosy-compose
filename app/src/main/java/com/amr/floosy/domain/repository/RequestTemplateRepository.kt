package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.RequestTemplate
import kotlinx.coroutines.flow.Flow

interface RequestTemplateRepository {
    fun getAll(): Flow<List<RequestTemplate>>
    suspend fun insert(template: RequestTemplate): Long
    suspend fun deleteById(id: Long)
}