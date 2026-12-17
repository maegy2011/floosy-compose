package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sched_items")
data class SchedItemEntity(
    @PrimaryKey val id: String,
    val text: String = "",
    val mode: Int = 0,
    val dt: String = "",
    val repeat: Boolean = false,
    val enabled: Boolean = true
)