package com.amr.floosy.domain.model

data class BankCard(
    val id: String,
    val name: String = "",
    val accountNo: String = "",
    val accountType: String = "حساب Debit",
    val message: String = "",
    val balance: Double = 0.0,
    val bankId: String = "",
    val image: String = "",
    val periodStart: Long = 0L,
    val periodBalance: Double = 0.0
)

data class BankMovement(
    val movementId: Long = 0,
    val cardId: String,
    val amount: Double = 0.0,
    val account: String = "",
    val type: String = "يدوي",
    val dateTime: String = "",
    val stamp: Long = 0L,
    val purpose: String = ""
)

data class VisaCard(
    val id: String,
    val name: String = "",
    val accountNo: String = "",
    val accountType: String = "Visa",
    val message: String = "",
    val balance: Double = 0.0,
    val bankId: String = "",
    val image: String = "",
    val periodStart: Long = 0L,
    val periodBalance: Double = 0.0
)

data class InstallmentPlan(
    val id: String,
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

data class SalaryPost(
    val id: Long = 0,
    val amount: Double = 0.0,
    val dateTime: String = ""
)

data class SchedItem(
    val id: String,
    val text: String = "",
    val mode: Int = 0,
    val dt: String = "",
    val repeat: Boolean = false,
    val enabled: Boolean = true
)

data class RequestTemplate(val id: Long = 0, val text: String = "")

data class RequestMin(
    val threshold: Double = 0.0,
    val dismissed: Double = 0.0,
    val hasDismissed: Boolean = false,
    val snoozedUntil: Long = 0L
)

data class TransferFee(
    val bankId: String,
    val targetKey: String,
    val mode: Int = 0,
    val value: Double = 0.0
)

data class AdminFee(
    val cardId: String,
    val amount: Double = 0.0,
    val mode: Int = 0,
    val history: String = ""
)

data class CentralCard(val id: String, val name: String = "")

data class CentralRule(
    val id: String,
    val centralCardId: String,
    val text: String = "",
    val kind: String = "خصم"
)

data class CentralManual(
    val id: Long = 0,
    val centralCardId: String,
    val amount: Double = 0.0,
    val dateTime: String = "",
    val stamp: Long = 0L,
    val purpose: String = ""
)