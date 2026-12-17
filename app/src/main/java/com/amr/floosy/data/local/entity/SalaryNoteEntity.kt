package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "salary_notes")
data class SalaryNoteEntity(
    @PrimaryKey val key: String,
    val year: Int = 0,
    val month: Int = 0,
    val note: String = ""
)
