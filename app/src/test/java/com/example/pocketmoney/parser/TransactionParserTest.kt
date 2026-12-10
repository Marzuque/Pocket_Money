package com.example.pocketmoney.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionParserTest {

    @Test
    fun wellsFargoPurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.wf.wellsfargomobile",
            title = "Wells Fargo alert",
            text = "Purchase of $24.18 at TARGET on card ending 1234."
        )

        assertNotNull(result)
        assertEquals(2418L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("TARGET", result?.merchant)
        assertEquals("1234", result?.accountLastFour)
    }

    @Test
    fun chasePurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Chase alert",
            text = "Your $65.42 purchase at COSTCO was approved."
        )

        assertNotNull(result)
        assertEquals(6542L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("COSTCO", result?.merchant)
    }

    @Test
    fun citiPurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.citi.citimobile",
            title = "Citi alert",
            text = "A charge of $12.99 at NETFLIX was made on card ending 5678."
        )

        assertNotNull(result)
        assertEquals(1299L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("NETFLIX", result?.merchant)
        assertEquals("5678", result?.accountLastFour)
    }

    @Test
    fun capitalOnePurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.konylabs.capitalone",
            title = "Capital One alert",
            text = "You spent $18.75 at STARBUCKS."
        )

        assertNotNull(result)
        assertEquals(1875L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("STARBUCKS", result?.merchant)
    }

    @Test
    fun chimeDeposit_isIncome() {
        val result = TransactionParser.parse(
            sourcePackage = "com.onedebit.chime",
            title = "Chime alert",
            text = "Direct deposit of $1,250.00 was deposited into your account."
        )

        assertNotNull(result)
        assertEquals(125000L, result?.amountInCents)
        assertEquals(TransactionType.INCOME, result?.type)
    }

    @Test
    fun amexPurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage =
                "com.americanexpress.android.acctsvcs.us",
            title = "American Express alert",
            text = "A charge for $89.31 at HOME DEPOT was approved."
        )

        assertNotNull(result)
        assertEquals(8931L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("HOME DEPOT", result?.merchant)
    }

    @Test
    fun cardPayment_isNotAnExpense() {
        val result = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Payment alert",
            text = "Your credit card payment of $300.00 was received."
        )

        assertNotNull(result)
        assertEquals(30000L, result?.amountInCents)
        assertEquals(TransactionType.PAYMENT, result?.type)
    }

    @Test
    fun refund_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.discoverfinancial.mobile",
            title = "Refund alert",
            text = "A refund of $42.50 from WALMART was credited to your card."
        )

        assertNotNull(result)
        assertEquals(4250L, result?.amountInCents)
        assertEquals(TransactionType.REFUND, result?.type)
        assertEquals("WALMART", result?.merchant)
    }

    @Test
    fun declinedPurchase_isParsedCorrectly() {
        val result = TransactionParser.parse(
            sourcePackage = "com.wf.wellsfargomobile",
            title = "Declined alert",
            text = "A purchase of $77.00 at BEST BUY was declined."
        )

        assertNotNull(result)
        assertEquals(7700L, result?.amountInCents)
        assertEquals(TransactionType.DECLINED, result?.type)
        assertEquals("BEST BUY", result?.merchant)
    }

    @Test
    fun balanceNotification_isIgnored() {
        val result = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Account balance",
            text = "Your available balance is $2,450.00."
        )

        assertNull(result)
    }

    @Test
    fun verificationCode_isIgnored() {
        val result = TransactionParser.parse(
            sourcePackage = "com.citi.citimobile",
            title = "Security alert",
            text = "Your verification code is 482931."
        )

        assertNull(result)
    }

    @Test
    fun unknownApp_isIgnored() {
        val result = TransactionParser.parse(
            sourcePackage = "com.instagram.android",
            title = "Shopping post",
            text = "Purchase this product for $25.00."
        )

        assertNull(result)
    }
    @Test
    fun smsReceivedMoney_isIncome() {
        val result = TransactionParser.parse(
            sourcePackage = "com.samsung.android.messaging",
            title = "Clara",
            text = "You received $56.7 from Clara"
        )

        assertNotNull(result)
        assertEquals(5670L, result?.amountInCents)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals("Clara", result?.merchant)
    }

    @Test
    fun smsSpentMoney_isExpense() {
        val result = TransactionParser.parse(
            sourcePackage = "com.samsung.android.messaging",
            title = "Bank Alert",
            text = "You spent $56.7 at Walmart"
        )

        assertNotNull(result)
        assertEquals(5670L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("Walmart", result?.merchant)
    }

    @Test
    fun zelleReceived_isIncome() {
        val result = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Zelle alert",
            text = "You received $75.25 from Clara with Zelle."
        )

        assertNotNull(result)
        assertEquals(7525L, result?.amountInCents)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals("Clara with Zelle", result?.merchant)
    }
    @Test
    fun zelleSent_isExpense() {
        val result = TransactionParser.parse(
            sourcePackage = "com.wf.wellsfargomobile",
            title = "Zelle alert",
            text = "You sent $40.00 to Marzuque with Zelle."
        )

        assertNotNull(result)
        assertEquals(4000L, result?.amountInCents)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals("Marzuque", result?.merchant)
    }
    @Test
    fun personSentYouZelle_isIncome() {
        val result = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Zelle",
            text = "Clara sent you $125.00 with Zelle."
        )

        assertNotNull(result)
        assertEquals(12500L, result?.amountInCents)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals("Clara", result?.merchant)
    }

}