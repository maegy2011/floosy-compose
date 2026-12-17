package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "central_cards")
data class CentralCardEntity(
    @PrimaryKey val id: String,
    val name: String = ""
)