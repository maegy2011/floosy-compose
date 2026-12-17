package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_min")
data class RequestMinEntity(
    @PrimaryKey val id: Int = 1,
    val threshold: Double = 0.0,
    val dismissed: Double = 0.0,
    val hasDismissed: Boolean = false,
    val snoozedUntil: Long = 0L
)