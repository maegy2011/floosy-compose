package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.CardText
import com.amr.floosy.domain.model.DebtTemplate
import com.amr.floosy.domain.model.InstallmentPosted
import com.amr.floosy.domain.model.VisaMonthOp
import kotlinx.coroutines.flow.Flow

interface InstallmentPostedRepository {
    fun getAll(): Flow<List<InstallmentPosted>>
    fun getByPlan(planId: String): Flow<List<InstallmentPosted>>
    suspend fun getByCardOnce(cardId: String): List<InstallmentPosted>
    suspend fun insert(row: InstallmentPosted)
    suspend fun insertAll(rows: List<InstallmentPosted>)
    suspend fun deleteByPlan(planId: String)
    suspend fun deleteById(id: String)
    suspend fun clear()
}

interface CardTextRepository {
    fun getAll(): Flow<List<CardText>>
    suspend fun getOnce(id: String): CardText?
    suspend fun upsert(row: CardText)
    suspend fun deleteById(id: String)
    suspend fun clear()
}

interface DebtTemplateRepository {
    fun getAll(): Flow<List<DebtTemplate>>
    suspend fun getOnce(cardId: String): DebtTemplate?
    suspend fun upsert(row: DebtTemplate)
    suspend fun deleteById(cardId: String)
    suspend fun clear()
}

interface VisaMonthOpRepository {
    fun getAll(): Flow<List<VisaMonthOp>>
    fun getByCard(cardId: String): Flow<List<VisaMonthOp>>
    fun getByMonth(cardId: String, monthKey: String): Flow<List<VisaMonthOp>>
    suspend fun insert(row: VisaMonthOp)
    suspend fun insertAll(rows: List<VisaMonthOp>)
    suspend fun deleteById(id: String)
    suspend fun deleteByCard(cardId: String)
    suspend fun clear()
}
