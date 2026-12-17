package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debt_templates")
data class DebtTemplateEntity(
    @PrimaryKey val cardId: String,
    val text: String = ""
)
