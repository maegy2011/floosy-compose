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
        """(?:amount|mبلغ|مبلغ|المبلغ|ريال|SAR|SR|ريال\s*سعودي|EGP|LE|جنيه)\s*[:=]?\s*([\d][\d,\.]*)""",
        RegexOption.IGNORE_CASE
    )
    private val fallbackAmountRegex = Regex("""([\d][\d,\.]*)""")
    private val accountRegex = Regex("""(?:account|حساب|acct|card|بطاقة)\s*[:#-]?\s*([A-Za-z0-9*]{4,})""", RegexOption.IGNORE_CASE)
    private val merchantRegex = Regex("""(?:at|@|merchant|تاجر|من)\s+([A-Za-z0-9\u0600-\u06FF &'-]{2,})""", RegexOption.IGNORE_CASE)

    /** تحويل الأرقام العربية/الفارسية إلى لاتينية قبل تحليل المبالغ. */
    fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                '\u066B' -> '.'
                '\u066C' -> ','
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun hasAny(text: String, vararg words: String): Boolean {
        for (w in words) if (text.contains(w)) return true
        return false
    }

    fun parse(text: String): SmsTransaction {
        val t = normalizeDigits(text)
        val amountMatch = amountRegex.find(t) ?: fallbackAmountRegex.find(t)
        val amount = amountMatch?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
        val lower = t.lowercase(Locale.US)
        val currency = when {
            lower.contains("sar") || t.contains("ريال") -> "SAR"
            lower.contains("egp") || t.contains("جنيه") || t.contains("ج.م") -> "EGP"
            lower.contains("usd") || t.contains("$") -> "USD"
            else -> null
        }
        val account = accountRegex.find(t)?.groupValues?.get(1)
        val merchant = merchantRegex.find(t)?.groupValues?.get(1)?.trim()
        val type = when {
            hasAny(
                lower, "debit", "purchase", "withdraw",
                "خصم", "سحب", "شراء", "مدين"
            ) -> "debit"
            hasAny(
                lower, "credit", "deposit",
                "إيداع", "ايداع", "إضافة", "اضافة", "دائن", "استلام"
            ) -> "credit"
            else -> null
        }
        return SmsTransaction(amount = amount, currency = currency, account = account, merchant = merchant, type = type)
    }

    fun parseAll(texts: List<String>): List<SmsTransaction> = texts.map(::parse)
}
