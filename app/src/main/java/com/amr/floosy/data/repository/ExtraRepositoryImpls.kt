package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.CardTextDao
import com.amr.floosy.data.local.dao.DebtTemplateDao
import com.amr.floosy.data.local.dao.InstallmentPostedDao
import com.amr.floosy.data.local.dao.VisaMonthOpDao
import com.amr.floosy.data.local.entity.CardTextEntity
import com.amr.floosy.data.local.entity.DebtTemplateEntity
import com.amr.floosy.data.local.entity.InstallmentPostedEntity
import com.amr.floosy.data.local.entity.VisaMonthOpEntity
import com.amr.floosy.domain.model.CardText
import com.amr.floosy.domain.model.DebtTemplate
import com.amr.floosy.domain.model.InstallmentPosted
import com.amr.floosy.domain.model.VisaMonthOp
import com.amr.floosy.domain.repository.CardTextRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class InstallmentPostedRepositoryImpl @Inject constructor(
    private val dao: InstallmentPostedDao
) : InstallmentPostedRepository {
    override fun getAll(): Flow<List<InstallmentPosted>> = dao.getAll().map { l -> l.map { it.m() } }
    override fun getByPlan(planId: String): Flow<List<InstallmentPosted>> = dao.getByPlan(planId).map { l -> l.map { it.m() } }
    override suspend fun getByCardOnce(cardId: String): List<InstallmentPosted> = dao.getByCardOnce(cardId).map { it.m() }
    override suspend fun insert(row: InstallmentPosted) = dao.insert(row.e())
    override suspend fun insertAll(rows: List<InstallmentPosted>) = dao.insertAll(rows.map { it.e() })
    override suspend fun deleteByPlan(planId: String) = dao.deleteByPlan(planId)
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

class CardTextRepositoryImpl @Inject constructor(
    private val dao: CardTextDao
) : CardTextRepository {
    override fun getAll(): Flow<List<CardText>> = dao.getAll().map { l -> l.map { it.m() } }
    override suspend fun getOnce(id: String): CardText? = dao.getOnce(id)?.m()
    override suspend fun upsert(row: CardText) = dao.upsert(row.e())
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun clear() = dao.deleteAll()
}

class DebtTemplateRepositoryImpl @Inject constructor(
    private val dao: DebtTemplateDao
) : DebtTemplateRepository {
    override fun getAll(): Flow<List<DebtTemplate>> = dao.getAll().map { l -> l.map { it.m() } }
    override suspend fun getOnce(cardId: String): DebtTemplate? = dao.getOnce(cardId)?.m()
    override suspend fun upsert(row: DebtTemplate) = dao.upsert(row.e())
    override suspend fun deleteById(cardId: String) = dao.deleteById(cardId)
    override suspend fun clear() = dao.deleteAll()
}

class VisaMonthOpRepositoryImpl @Inject constructor(
    private val dao: VisaMonthOpDao
) : VisaMonthOpRepository {
    override fun getAll(): Flow<List<VisaMonthOp>> = dao.getAll().map { l -> l.map { it.m() } }
    override fun getByCard(cardId: String): Flow<List<VisaMonthOp>> = dao.getByCard(cardId).map { l -> l.map { it.m() } }
    override fun getByMonth(cardId: String, monthKey: String): Flow<List<VisaMonthOp>> = dao.getByMonth(cardId, monthKey).map { l -> l.map { it.m() } }
    override suspend fun insert(row: VisaMonthOp) = dao.insert(row.e())
    override suspend fun insertAll(rows: List<VisaMonthOp>) = dao.insertAll(rows.map { it.e() })
    override suspend fun deleteById(id: String) = dao.deleteById(id)
    override suspend fun deleteByCard(cardId: String) = dao.deleteByCard(cardId)
    override suspend fun clear() = dao.deleteAll()
}

private fun InstallmentPostedEntity.m() = InstallmentPosted(id, planId, cardId, seq, amount, dateTime, stamp)
private fun InstallmentPosted.e() = InstallmentPostedEntity(id, planId, cardId, seq, amount, dateTime, stamp)
private fun CardTextEntity.m() = CardText(id, bank, account4, balance)
private fun CardText.e() = CardTextEntity(id, bank, account4, balance)
private fun DebtTemplateEntity.m() = DebtTemplate(cardId, text)
private fun DebtTemplate.e() = DebtTemplateEntity(cardId, text)
private fun VisaMonthOpEntity.m() = VisaMonthOp(id, cardId, monthKey, amount, account, type, dateTime, stamp, body, ruleId, sender)
private fun VisaMonthOp.e() = VisaMonthOpEntity(id, cardId, monthKey, amount, account, type, dateTime, stamp, body, ruleId, sender)
