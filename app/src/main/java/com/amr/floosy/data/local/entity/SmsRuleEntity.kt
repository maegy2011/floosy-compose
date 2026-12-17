package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sms_rules", indices = [Index("cardId")])
data class SmsRuleEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val text: String = "",
    val kind: String = "خصم",
    val created: Long = 0L
)
