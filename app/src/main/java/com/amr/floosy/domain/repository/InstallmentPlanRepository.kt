package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.InstallmentPlan
import kotlinx.coroutines.flow.Flow

interface InstallmentPlanRepository {
    fun getByCard(cardId: String): Flow<List<InstallmentPlan>>
    suspend fun getById(id: String): InstallmentPlan?
    suspend fun insert(plan: InstallmentPlan)
    suspend fun update(plan: InstallmentPlan)
    suspend fun deleteById(id: String)
}