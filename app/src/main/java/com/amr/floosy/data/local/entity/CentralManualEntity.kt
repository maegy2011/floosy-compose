package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "central_manuals",
    foreignKeys = [
        ForeignKey(
            entity = CentralCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["centralCardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("centralCardId")]
)
data class CentralManualEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val centralCardId: String,
    val amount: Double = 0.0,
    val dateTime: String = "",
    val stamp: Long = 0L,
    val purpose: String = ""
)