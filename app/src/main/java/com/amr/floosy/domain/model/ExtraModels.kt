package com.amr.floosy.domain.model

data class InstallmentPosted(
    val id: String,
    val planId: String = "",
    val cardId: String = "",
    val seq: Int = 0,
    val amount: Double = 0.0,
    val dateTime: String = "",
    val stamp: Long = 0L
)

data class CardText(
    val id: String,
    val bank: String = "",
    val account4: String = "",
    val balance: Double = 0.0
)

data class DebtTemplate(
    val cardId: String,
    val text: String = ""
)

data class VisaMonthOp(
    val id: String,
    val cardId: String = "",
    val monthKey: String = "",
    val amount: Double = 0.0,
    val account: String = "",
    val type: String = "",
    val dateTime: String = "",
    val stamp: Long = 0L,
    val body: String = "",
    val ruleId: String = "",
    val sender: String = ""
)
