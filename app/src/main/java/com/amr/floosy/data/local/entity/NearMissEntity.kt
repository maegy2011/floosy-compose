package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "near_miss", indices = [Index("scope")])
data class NearMissEntity(
    @PrimaryKey val id: String,
    val scope: String = "",
    val ruleId: String = "",
    val body: String = "",
    val stamp: Long = 0L
)
