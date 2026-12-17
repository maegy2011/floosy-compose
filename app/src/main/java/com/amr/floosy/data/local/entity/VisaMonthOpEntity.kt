package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "visa_month_ops", indices = [Index("cardId")])
data class VisaMonthOpEntity(
    @PrimaryKey val id: String,
    val cardId: String = "",
    val monthKey: String = "",
    val amount: Double = 0.0,
    val account: String = "",
    val type: String = "",
    val dateTime: String = "",
    val stamp: Long = 0L,
    val body: String = "",
    val ruleId: String = "",
    val sender: String = ""
)
