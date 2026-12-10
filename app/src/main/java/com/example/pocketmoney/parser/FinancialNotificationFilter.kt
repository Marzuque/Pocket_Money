package com.example.pocketmoney.parser

object FinancialNotificationFilter {

    private val financialKeywords = listOf(
        "purchase",
        "purchased",
        "transaction",
        "spent",
        "charge",
        "charged",
        "debit",
        "credit",
        "deposit",
        "withdrawal",
        "withdrawn",
        "payment",
        "refund",
        "refunded",
        "transfer",
        "transferred",
        "zelle",
        "atm",
        "balance",
        "account",
        "card ending",
        "card was used",
        "direct deposit",
        "merchant",
        "overdraft",
        "fee",
        "declined",
        "approved",
        "received money",
        "sent money",
        "received",
        "receive",
        "sent",
        "money received",
        "money sent",
        "venmo",
        "cash app",
        "paypal",
        "apple cash",
        "google pay",
        "paid",
        "debited",
        "credited",
        "ach",
        "wire",
        "authorized"
    )

    private val nonTransactionPhrases = listOf(
        "available balance",
        "current balance",
        "statement balance",
        "minimum payment due",
        "payment due date",
        "credit limit",
        "cash back",
        "reward points",
        "credit score",
        "special offer",
        "pre-approved",
        "preapproved",
        "verification code",
        "security code",
        "one-time code",
        "one time code",
        "otp"
    )

    private val currencyPatterns = listOf(
        Regex(
            pattern = """\$\s*\d+(?:,\d{3})*(?:\.\d{1,2})?"""
        ),
        Regex(
            pattern = """\bUSD\s*\d+(?:,\d{3})*(?:\.\d{1,2})?\b""",
            option = RegexOption.IGNORE_CASE
        )
    )

    fun looksFinancial(
        title: String?,
        text: String?
    ): Boolean {
        val fullText = listOfNotNull(title, text)
            .joinToString(" ")
            .trim()

        if (fullText.isBlank()) {
            return false
        }

        val hasFinancialKeyword =
            financialKeywords.any { keyword ->
                fullText.contains(
                    keyword,
                    ignoreCase = true
                )
            }

        val hasCurrencyAmount =
            currencyPatterns.any { pattern ->
                pattern.containsMatchIn(fullText)
            }

        return hasFinancialKeyword && hasCurrencyAmount
    }

    fun isNonTransactionNoise(text: String): Boolean {
        return nonTransactionPhrases.any { phrase ->
            text.contains(phrase, ignoreCase = true)
        }
    }
}