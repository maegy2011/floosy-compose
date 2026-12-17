package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "central_rules",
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
data class CentralRuleEntity(
    @PrimaryKey val id: String,
    val centralCardId: String,
    val text: String = "",
    val kind: String = "خصم"
)