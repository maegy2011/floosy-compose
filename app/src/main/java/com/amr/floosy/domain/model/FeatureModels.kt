package com.amr.floosy.domain.model

data class SmsRule(
    val id: String,
    val cardId: String,
    val text: String = "",
    val kind: String = "خصم",
    val created: Long = 0L
)

data class NearMiss(
    val id: String,
    val scope: String = "",
    val ruleId: String = "",
    val body: String = "",
    val stamp: Long = 0L
)

data class BalanceAlert(
    val id: String,
    val bank: String = "",
    val account: String = "",
    val amount: Double = 0.0
)

data class HomeTile(
    val id: String,
    val type: Int = 0,
    val title: String = "",
    val refId: String = "",
    val iconPath: String = "",
    val iconRes: Int = 0,
    val position: Int = 0,
    val locked: Boolean = false
)

data class Opening(
    val scope: String,
    val start: Long = 0L,
    val balance: Double = 0.0
)

data class SmsIgnore(
    val key: String,
    val stamp: Long = 0L
)
