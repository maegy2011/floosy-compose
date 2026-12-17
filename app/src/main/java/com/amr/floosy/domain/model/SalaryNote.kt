package com.amr.floosy.domain.model

data class SalaryNote(
    val key: String,
    val year: Int = 0,
    val month: Int = 0,
    val note: String = ""
)
