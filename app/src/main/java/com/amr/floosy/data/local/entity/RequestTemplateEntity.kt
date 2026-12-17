package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_templates")
data class RequestTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String = ""
)