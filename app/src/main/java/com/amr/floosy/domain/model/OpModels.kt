package com.amr.floosy.domain.model

data class OpMode(
    val id: String,
    val bank: String = "",
    val opKey: String = "",
    val mode: Int = 0
)

data class OpMonth(
    val id: String,
    val cardId: String = "",
    val opKey: String = "",
    val month: String = ""
)
