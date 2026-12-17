package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.InstallmentPlanDao
import com.amr.floosy.data.local.entity.InstallmentPlanEntity
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class InstallmentPlanRepositoryImpl @Inject constructor(
    private val dao: InstallmentPlanDao
) : InstallmentPlanRepository {
    override fun getByCard(cardId: String): Flow<List<InstallmentPlan>> = dao.getByCard(cardId).map { it.map(InstallmentPlanEntity::toDomain) }
    override suspend fun getById(id: String): InstallmentPlan? = dao.getById(id)?.toDomain()
    override suspend fun insert(plan: InstallmentPlan) = dao.insert(plan.toEntity())
    override suspend fun update(plan: InstallmentPlan) = dao.update(plan.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

private fun InstallmentPlanEntity.toDomain() = InstallmentPlan(
    id = id, cardId = cardId, name = name, accountNo = accountNo, amount = amount,
    count = count, firstDate = firstDate, dueDay = dueDay, kind = kind, rate = rate,
    posted = posted, dueMode = dueMode
)

private fun InstallmentPlan.toEntity() = InstallmentPlanEntity(
    id = id, cardId = cardId, name = name, accountNo = accountNo, amount = amount,
    count = count, firstDate = firstDate, dueDay = dueDay, kind = kind, rate = rate,
    posted = posted, dueMode = dueMode
)