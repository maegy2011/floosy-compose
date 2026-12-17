package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "installment_plans",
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
data class InstallmentPlanEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val name: String = "",
    val accountNo: String = "",
    val amount: Double = 0.0,
    val count: Int = 1,
    val firstDate: String = "",
    val dueDay: Int = 1,
    val kind: String = "ثابت",
    val rate: Double = 0.0,
    val posted: Int = 0,
    val dueMode: String = "ثابت"
)