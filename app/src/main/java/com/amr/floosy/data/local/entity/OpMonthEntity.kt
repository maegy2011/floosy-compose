package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "op_months")
data class OpMonthEntity(
    @PrimaryKey val id: String,
    val cardId: String = "",
    val opKey: String = "",
    val month: String = ""
)
