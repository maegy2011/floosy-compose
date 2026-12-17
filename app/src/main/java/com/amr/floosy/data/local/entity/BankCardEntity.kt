package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bank_cards")
data class BankCardEntity(
    @PrimaryKey val id: String,
    val name: String = "",
    val accountNo: String = "",
    val accountType: String = "حساب Debit",
    val message: String = "",
    val balance: Double = 0.0,
    val bankId: String = "",
    val image: String = "",
    val periodStart: Long = 0L,
    val periodBalance: Double = 0.0
)