package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.SchedItem
import kotlinx.coroutines.flow.Flow

interface SchedItemRepository {
    fun getAll(): Flow<List<SchedItem>>
    suspend fun getById(id: String): SchedItem?
    suspend fun insert(item: SchedItem)
    suspend fun update(item: SchedItem)
    suspend fun deleteById(id: String)
}