package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.RequestMin
import kotlinx.coroutines.flow.Flow

interface RequestMinRepository {
    fun get(): Flow<RequestMin?>
    suspend fun getOnce(): RequestMin?
    suspend fun upsert(min: RequestMin)
}