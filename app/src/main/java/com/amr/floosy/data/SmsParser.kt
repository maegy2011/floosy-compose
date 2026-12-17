package com.amr.floosy.data

import java.util.Locale

data class SmsTransaction(
    val amount: Double? = null,
    val currency: String? = null,
    val account: String? = null,
    val merchant: String? = null,
    val type: String? = null
)

object SmsParser {

    private val amountRegex = Regex(
        """(?:amount|mبلغ|مبلغ|المبلغ|ريال|SAR|SR|ريال\s*سعودي)\s*[:=]?\s*([\d][\d,\.]*)""",
        RegexOption.IGNORE_CASE
    )
    private val fallbackAmountRegex = Regex("""([\d][\d,\.]*)""")
    private val accountRegex = Regex("""(?:account|حساب|acct|card|بطاقة)\s*[:#-]?\s*([A-Za-z0-9*]{4,})""", RegexOption.IGNORE_CASE)
    private val merchantRegex = Regex("""(?:at|@|merchant|تاجر|من)\s+([A-Za-z0-9\u0600-\u06FF &'-]{2,})""", RegexOption.IGNORE_CASE)

    fun parse(text: String): SmsTransaction {
        val amountMatch = amountRegex.find(text) ?: fallbackAmountRegex.find(text)
        val amount = amountMatch?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
        val currency = when {
            text.contains("SAR", ignoreCase = true) || text.contains("ريال") -> "SAR"
            text.contains("USD", ignoreCase = true) || text.contains("$") -> "USD"
            else -> null
        }
        val account = accountRegex.find(text)?.groupValues?.get(1)
        val merchant = merchantRegex.find(text)?.groupValues?.get(1)?.trim()
        val type = when {
            text.contains("debit", ignoreCase = true) || text.contains("سحب") || text.contains("purchase", ignoreCase = true) || text.contains("شراء") -> "debit"
            text.contains("credit", ignoreCase = true) || text.contains("إيداع") || text.contains("deposit", ignoreCase = true) -> "credit"
            else -> null
        }
        return SmsTransaction(amount = amount, currency = currency, account = account, merchant = merchant, type = type)
    }

    fun parseAll(texts: List<String>): List<SmsTransaction> = texts.map(::parse)
}