package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "openings")
data class OpeningEntity(
    @PrimaryKey val scope: String,
    val start: Long = 0L,
    val balance: Double = 0.0
)
