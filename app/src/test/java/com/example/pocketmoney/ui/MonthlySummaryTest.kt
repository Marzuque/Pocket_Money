package com.example.pocketmoney.ui

import com.example.pocketmoney.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId

class MonthlySummaryTest {

    @Test
    fun calculateMonthlySummary_computesNetPlusMinusBalanceAcrossTypes() {
        val month = YearMonth.of(2026, 12)
        val ts = month.atDay(5).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val transactions = listOf(
            TransactionEntity(
                id = 1,
                amountInCents = 200_000L, // +$2,000.00
                type = "INCOME",
                merchant = "Payroll",
                sourcePackage = "com.wf.wellsfargomobile",
                timestamp = ts,
                notificationKey = "k1"
            ),
            TransactionEntity(
                id = 2,
                amountInCents = 45_00L, // -$45.00
                type = "EXPENSE",
                merchant = "Zelle - Alex",
                sourcePackage = "com.infonow.bofa",
                timestamp = ts,
                notificationKey = "k2"
            ),
            TransactionEntity(
                id = 3,
                amountInCents = 15_00L, // +$15.00 refund
                type = "REFUND",
                merchant = "Target",
                sourcePackage = "com.chase.sig.android",
                timestamp = ts,
                notificationKey = "k3"
            ),
            TransactionEntity(
                id = 4,
                amountInCents = 5_00L, // -$5.00 fee
                type = "FEE",
                merchant = "Bank Fee",
                sourcePackage = "com.wf.wellsfargomobile",
                timestamp = ts,
                notificationKey = "k4"
            ),
            TransactionEntity(
                id = 5,
                amountInCents = 300_00L, // neutral credit card payment
                type = "PAYMENT",
                merchant = "Chase",
                sourcePackage = "com.chase.sig.android",
                timestamp = ts,
                notificationKey = "k5"
            ),
            TransactionEntity(
                id = 6,
                amountInCents = 77_00L, // neutral declined
                type = "DECLINED",
                merchant = "Best Buy",
                sourcePackage = "com.wf.wellsfargomobile",
                timestamp = ts,
                notificationKey = "k6"
            )
        )

        val summary = calculateMonthlySummary(transactions, month)

        assertEquals(200_000L, summary.totalIncome)
        assertEquals(15_00L, summary.totalRefunds)
        assertEquals(50_00L, summary.totalExpenses)
        assertEquals(196_500L, summary.balance)
    }
}
