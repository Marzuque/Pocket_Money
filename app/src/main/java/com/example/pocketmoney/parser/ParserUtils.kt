package com.example.pocketmoney.parser

import java.math.BigDecimal
import java.math.RoundingMode

object ParserUtils {

    private val dollarAmountPatterns = listOf(
        Regex(
            """(?:USD\s*)?\$\s*(\d+(?:,\d{3})*)(?:\.(\d{1,2}))?""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """(?:USD\s+)(\d+(?:,\d{3})*)(?:\.(\d{1,2}))?""",
            RegexOption.IGNORE_CASE
        )
    )

    private val accountPattern = Regex(
        """(?:ending|ends in|ending in|acct|account|card)\s*(?:in|\*)*\s*(\d{4})""",
        RegexOption.IGNORE_CASE
    )

    fun extractAmountInCents(
        text: String
    ): Long? {
        val match = dollarAmountPatterns
            .firstNotNullOfOrNull { it.find(text) }
            ?: return null

        val whole = match.groupValues[1]
            .replace(",", "")

        val decimal = match.groupValues[2]
            .padEnd(2, '0')
            .ifBlank { "00" }

        return try {
            BigDecimal("$whole.$decimal")
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact()
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun extractAccountLastFour(
        text: String
    ): String? {
        return accountPattern
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
    }

    fun extractMerchantAfter(
        text: String,
        words: List<String>
    ): String? {

        val stoppingPhrases = listOf(
            " on card",
            " on your card",
            " using card",
            " with card",
            " was approved",
            " has been approved",
            " was declined",
            " has been declined",
            " was made",
            " was credited",
            " has been credited",
            " was posted",
            " has posted",
            " was processed",
            " has been processed",
            " was reversed",
            " has been reversed",
            " ending in",
            " ending ",
            " card ending",
            " account ending",
            " acct ending",
            " with zelle"
        )

        for (word in words) {
            val pattern = Regex(
                pattern = """\b${Regex.escape(word)}\s+(.+?)(?:[.,]|$)""",
                option = RegexOption.IGNORE_CASE
            )

            val rawMerchant = pattern
                .find(text)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
                ?: continue

            var cleanedMerchant = rawMerchant

            stoppingPhrases.forEach { phrase ->
                val position = cleanedMerchant.indexOf(
                    string = phrase,
                    ignoreCase = true
                )

                if (position >= 0) {
                    cleanedMerchant = cleanedMerchant
                        .substring(0, position)
                        .trim()
                }
            }

            cleanedMerchant = cleanedMerchant
                .trim()
                .trim(',', '.', '-', ':')
                .trim()

            if (cleanedMerchant.isNotBlank()) {
                return cleanedMerchant
            }
        }

        return null
    }

    fun containsAny(
        text: String,
        phrases: List<String>
    ): Boolean {
        return phrases.any {
            text.contains(it, ignoreCase = true)
        }
    }
}