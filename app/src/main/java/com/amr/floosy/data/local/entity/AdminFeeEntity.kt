package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "admin_fees")
data class AdminFeeEntity(
    @PrimaryKey val cardId: String,
    val amount: Double = 0.0,
    val mode: Int = 0,
    val history: String = ""
)