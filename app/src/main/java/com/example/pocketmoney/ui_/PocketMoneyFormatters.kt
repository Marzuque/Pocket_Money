package com.example.pocketmoney.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

internal fun formatMoney(amountInCents: Long): String {
    return NumberFormat
        .getCurrencyInstance(Locale.US)
        .format(amountInCents / 100.0)
}

internal fun formatSignedMoney(amountInCents: Long): String {
    return when {
        amountInCents > 0L -> "+${formatMoney(amountInCents)}"
        amountInCents < 0L -> "−${formatMoney(-amountInCents)}"
        else -> formatMoney(0L)
    }
}

internal fun formatTimeOnly(timestamp: Long): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
}

internal fun formatFullDateTime(timestamp: Long): String {
    return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(timestamp))
}

internal fun formatDayHeader(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
}

internal fun toLocalDate(timestamp: Long): LocalDate {
    return Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
}

internal fun dollarsToCents(value: String): Long? {
    val cleaned = value
        .trim()
        .removePrefix("$")
        .replace(",", "")

    if (cleaned.isBlank()) {
        return null
    }

    return try {
        BigDecimal(cleaned)
            .setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .longValueExact()
    } catch (_: NumberFormatException) {
        null
    } catch (_: ArithmeticException) {
        null
    }
}

internal fun sourceDisplayName(sourcePackage: String): String {
    return when (sourcePackage) {
        "com.wf.wellsfargomobile" -> "Wells Fargo"
        "com.chase.sig.android" -> "Chase"
        "com.citi.citimobile" -> "Citi"
        "com.discoverfinancial.mobile" -> "Discover"
        "com.konylabs.capitalone" -> "Capital One"
        "com.onedebit.chime" -> "Chime"
        "com.americanexpress.android.acctsvcs.us" -> "American Express"
        "com.infonow.bofa" -> "Bank of America"
        "com.venmo" -> "Venmo"
        "com.squareup.cash" -> "Cash App"
        "com.paypal.android.p2pmobile" -> "PayPal"
        "com.google.android.apps.messaging" -> "Google Messages"
        "com.samsung.android.messaging" -> "Samsung Messages"
        "manual-entry", "manual-test" -> "Manual Entry"
        "parser-test" -> "Parser Test"
        else -> sourcePackage.substringAfterLast('.').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
    }
}

internal fun transactionDisplayName(type: String): String {
    return when (type) {
        "INCOME" -> "Income"
        "EXPENSE" -> "Expense"
        "REFUND" -> "Refund"
        "PAYMENT" -> "Card payment"
        "TRANSFER" -> "Transfer"
        "ATM_WITHDRAWAL" -> "ATM withdrawal"
        "FEE" -> "Bank fee"
        "DECLINED" -> "Declined"
        "UNKNOWN" -> "Unknown"
        else -> "Transaction"
    }
}

internal fun transactionSign(type: String): String {
    return when (type) {
        "INCOME", "REFUND" -> "+"
        "EXPENSE", "FEE", "ATM_WITHDRAWAL" -> "−"
        else -> ""
    }
}
