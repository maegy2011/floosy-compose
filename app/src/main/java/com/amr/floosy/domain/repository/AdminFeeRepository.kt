package com.amr.floosy.domain.repository

import com.amr.floosy.domain.model.AdminFee

interface AdminFeeRepository {
    suspend fun get(cardId: String): AdminFee?
    suspend fun upsert(fee: AdminFee)
    suspend fun delete(cardId: String)
}