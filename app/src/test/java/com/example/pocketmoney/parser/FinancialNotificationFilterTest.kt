package com.example.pocketmoney.parser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialNotificationFilterTest {

    @Test
    fun bankPurchaseMessage_isFinancial() {
        val result =
            FinancialNotificationFilter.looksFinancial(
                title = "Chase alert",
                text = "Your card purchase of $25.00 at Target was approved."
            )

        assertTrue(result)
    }

    @Test
    fun depositMessage_isFinancial() {
        val result =
            FinancialNotificationFilter.looksFinancial(
                title = "Account alert",
                text = "A direct deposit of $1,200.00 was received."
            )

        assertTrue(result)
    }

    @Test
    fun normalConversation_isIgnored() {
        val result =
            FinancialNotificationFilter.looksFinancial(
                title = "Alex",
                text = "Dinner was great. See you tomorrow."
            )

        assertFalse(result)
    }

    @Test
    fun shoppingConversationWithoutBankKeyword_isIgnored() {
        val result =
            FinancialNotificationFilter.looksFinancial(
                title = "Alex",
                text = "That jacket costs $25.00."
            )

        assertFalse(result)
    }

    @Test
    fun keywordWithoutMoney_isIgnored() {
        val result =
            FinancialNotificationFilter.looksFinancial(
                title = "Alex",
                text = "I spent the evening studying."
            )

        assertFalse(result)
    }
    @Test
    fun receivedMoneyMessage_isFinancial() {
        assertTrue(
            FinancialNotificationFilter.looksFinancial(
                title = "Clara",
                text = "You received $56.7 from Clara"
            )
        )
    }

    @Test
    fun spentMoneyMessage_isFinancial() {
        assertTrue(
            FinancialNotificationFilter.looksFinancial(
                title = "Bank Alert",
                text = "You spent $56.7 at Walmart"
            )
        )
    }
}