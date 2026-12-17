package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "installment_posted", indices = [Index("planId")])
data class InstallmentPostedEntity(
    @PrimaryKey val id: String,
    val planId: String = "",
    val cardId: String = "",
    val seq: Int = 0,
    val amount: Double = 0.0,
    val dateTime: String = "",
    val stamp: Long = 0L
)
