package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.VisaCardDao
import com.amr.floosy.data.local.entity.VisaCardEntity
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.VisaCardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class VisaCardRepositoryImpl @Inject constructor(
    private val dao: VisaCardDao
) : VisaCardRepository {
    override fun getAll(): Flow<List<VisaCard>> = dao.getAll().map { it.map(VisaCardEntity::toDomain) }
    override suspend fun getById(id: String): VisaCard? = dao.getById(id)?.toDomain()
    override suspend fun insert(card: VisaCard) = dao.insert(card.toEntity())
    override suspend fun update(card: VisaCard) = dao.update(card.toEntity())
    override suspend fun delete(card: VisaCard) = dao.delete(card.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

private fun VisaCardEntity.toDomain() = VisaCard(
    id = id, name = name, accountNo = accountNo, accountType = accountType,
    message = message, balance = balance, bankId = bankId, image = image,
    periodStart = periodStart, periodBalance = periodBalance
)

private fun VisaCard.toEntity() = VisaCardEntity(
    id = id, name = name, accountNo = accountNo, accountType = accountType,
    message = message, balance = balance, bankId = bankId, image = image,
    periodStart = periodStart, periodBalance = periodBalance
)