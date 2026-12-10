package com.example.pocketmoney.ui

import com.example.pocketmoney.data.local.TransactionEntity
import java.time.YearMonth
import java.time.ZoneId

data class MonthlySummary(
    val month: YearMonth,
    val transactions: List<TransactionEntity>,
    val totalIncome: Long,
    val totalExpenses: Long,
    val totalRefunds: Long = 0L
) {
    val balance: Long
        get() = totalIncome + totalRefunds - totalExpenses
}

fun calculateMonthlySummary(
    allTransactions: List<TransactionEntity>,
    selectedMonth: YearMonth
): MonthlySummary {

    val zoneId = ZoneId.systemDefault()

    val monthlyTransactions = allTransactions.filter { transaction ->
        val transactionMonth = YearMonth.from(
            java.time.Instant
                .ofEpochMilli(transaction.timestamp)
                .atZone(zoneId)
        )

        transactionMonth == selectedMonth
    }

    val income = monthlyTransactions
        .filter { transaction ->
            transaction.type == "INCOME"
        }
        .sumOf { transaction ->
            transaction.amountInCents
        }

    val refunds = monthlyTransactions
        .filter { transaction ->
            transaction.type == "REFUND"
        }
        .sumOf { transaction ->
            transaction.amountInCents
        }

    val expenses = monthlyTransactions
        .filter { transaction ->
            transaction.type in setOf(
                "EXPENSE",
                "FEE",
                "ATM_WITHDRAWAL"
            )
        }
        .sumOf { transaction ->
            transaction.amountInCents
        }

    return MonthlySummary(
        month = selectedMonth,
        transactions = monthlyTransactions,
        totalIncome = income,
        totalExpenses = expenses,
        totalRefunds = refunds
    )
}
