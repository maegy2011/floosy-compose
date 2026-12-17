package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bank_movements",
    foreignKeys = [
        ForeignKey(
            entity = BankCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cardId")]
)
data class BankMovementEntity(
    @PrimaryKey(autoGenerate = true) val movementId: Long = 0,
    val cardId: String,
    val amount: Double = 0.0,
    val account: String = "",
    val type: String = "يدوي",
    val dateTime: String = "",
    val stamp: Long = 0L,
    val purpose: String = ""
)