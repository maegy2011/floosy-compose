package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "op_modes")
data class OpModeEntity(
    @PrimaryKey val id: String,
    val bank: String = "",
    val opKey: String = "",
    val mode: Int = 0
)
