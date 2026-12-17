package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transfer_fees", primaryKeys = ["bankId", "targetKey"])
data class TransferFeeEntity(
    val bankId: String,
    val targetKey: String,
    val mode: Int = 0,
    val value: Double = 0.0
)