package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "balance_alerts")
data class BalanceAlertEntity(
    @PrimaryKey val id: String,
    val bank: String = "",
    val account: String = "",
    val amount: Double = 0.0
)
