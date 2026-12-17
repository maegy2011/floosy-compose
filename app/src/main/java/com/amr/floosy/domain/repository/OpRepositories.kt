package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.OpMode
import com.amr.floosy.domain.model.OpMonth
import kotlinx.coroutines.flow.Flow

interface OpModeRepository {
    fun getAll(): Flow<List<OpMode>>
    suspend fun getOnce(id: String): OpMode?
    suspend fun upsert(item: OpMode)
    suspend fun deleteById(id: String)
    suspend fun clear()
}

interface OpMonthRepository {
    fun getAll(): Flow<List<OpMonth>>
    suspend fun getOnce(id: String): OpMonth?
    suspend fun upsert(item: OpMonth)
    suspend fun deleteById(id: String)
    suspend fun clear()
}
