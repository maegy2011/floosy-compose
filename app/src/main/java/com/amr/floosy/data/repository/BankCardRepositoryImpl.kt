package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.BankCardDao
import com.amr.floosy.data.local.dao.BankMovementDao
import com.amr.floosy.data.local.entity.BankCardEntity
import com.amr.floosy.data.local.entity.BankMovementEntity
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class BankCardRepositoryImpl @Inject constructor(
    private val dao: BankCardDao
) : BankCardRepository {
    override fun getAll(): Flow<List<BankCard>> = dao.getAll().map { it.map(BankCardEntity::toDomain) }
    override suspend fun getById(id: String): BankCard? = dao.getById(id)?.toDomain()
    override fun getByBank(bankId: String): Flow<List<BankCard>> = dao.getByBank(bankId).map { it.map(BankCardEntity::toDomain) }
    override suspend fun insert(card: BankCard) = dao.insert(card.toEntity())
    override suspend fun update(card: BankCard) = dao.update(card.toEntity())
    override suspend fun delete(card: BankCard) = dao.delete(card.toEntity())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
}

class BankMovementRepositoryImpl @Inject constructor(
    private val dao: BankMovementDao
) : BankMovementRepository {
    override fun getByCard(cardId: String): Flow<List<BankMovement>> = dao.getByCard(cardId).map { it.map(BankMovementEntity::toDomain) }
    override suspend fun insert(movement: BankMovement): Long = dao.insert(movement.toEntity())
    override suspend fun update(movement: BankMovement) = dao.update(movement.toEntity())
    override suspend fun delete(movement: BankMovement) = dao.delete(movement.toEntity())
    override suspend fun deleteByCard(cardId: String) = dao.deleteByCard(cardId)
}

private fun BankCardEntity.toDomain() = BankCard(
    id = id, name = name, accountNo = accountNo, accountType = accountType,
    message = message, balance = balance, bankId = bankId, image = image,
    periodStart = periodStart, periodBalance = periodBalance
)

private fun BankCard.toEntity() = BankCardEntity(
    id = id, name = name, accountNo = accountNo, accountType = accountType,
    message = message, balance = balance, bankId = bankId, image = image,
    periodStart = periodStart, periodBalance = periodBalance
)

private fun BankMovementEntity.toDomain() = BankMovement(
    movementId = movementId, cardId = cardId, amount = amount, account = account,
    type = type, dateTime = dateTime, stamp = stamp, purpose = purpose
)

private fun BankMovement.toEntity() = BankMovementEntity(
    movementId = movementId, cardId = cardId, amount = amount, account = account,
    type = type, dateTime = dateTime, stamp = stamp, purpose = purpose
)