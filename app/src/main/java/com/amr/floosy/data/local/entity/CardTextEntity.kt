package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "card_texts")
data class CardTextEntity(
    @PrimaryKey val id: String,
    val bank: String = "",
    val account4: String = "",
    val balance: Double = 0.0
)
