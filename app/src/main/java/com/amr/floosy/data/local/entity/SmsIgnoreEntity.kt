package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_ignores")
data class SmsIgnoreEntity(
    @PrimaryKey val key: String,
    val stamp: Long = 0L
)
