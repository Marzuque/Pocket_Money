package com.example.pocketmoney.parser

import com.example.pocketmoney.BuildConfig
import com.example.pocketmoney.ai.GeminiConfigStore
import com.example.pocketmoney.ai.GeminiParseResult
import com.example.pocketmoney.ai.GeminiSettings
import com.example.pocketmoney.ai.NotificationAiParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationProcessorTest {

    private class FakeAiParser(
        private val result: GeminiParseResult
    ) : NotificationAiParser {
        var calls = 0
        override fun parse(
            sourcePackage: String,
            title: String?,
            text: String?,
            settings: GeminiSettings
        ): GeminiParseResult {
            calls++
            return result
        }
    }

    private fun settings(
        apiKey: String = "key-123",
        geminiEnabled: Boolean = true,
        monitorAllApps: Boolean = true
    ) = GeminiSettings(
        apiKey = apiKey,
        model = GeminiConfigStore.DEFAULT_MODEL,
        geminiEnabled = geminiEnabled,
        monitorAllApps = monitorAllApps
    )

    @Test
    fun knownBankStandardAlert_usesLocalParserWithoutCallingAi() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val processor = NotificationProcessor(ai)

        val decision = processor.process(
            sourcePackage = "com.wf.wellsfargomobile",
            title = "Wells Fargo alert",
            text = "Purchase of $24.18 at TARGET on card ending 1234.",
            settings = settings()
        )

        assertTrue(decision is NotificationDecision.SaveTransaction)
        val saved = decision as NotificationDecision.SaveTransaction
        assertFalse(saved.parsedByAi)
        assertEquals(2418L, saved.transaction.amountInCents)
        assertEquals(TransactionType.EXPENSE, saved.transaction.type)
        assertEquals(0, ai.calls)
    }

    @Test
    fun unknownBankAppWithFinancialAlert_usesAiParserWhenMonitorAllAppsEnabled() {
        val ai = FakeAiParser(
            GeminiParseResult.Parsed(
                ParsedTransaction(
                    amountInCents = 4500L,
                    currency = "USD",
                    type = TransactionType.EXPENSE,
                    merchant = "Alex",
                    confidence = 93
                )
            )
        )
        val processor = NotificationProcessor(ai)

        val decision = processor.process(
            sourcePackage = "com.venmo",
            title = "Venmo",
            text = "You paid Alex $45.00",
            settings = settings(monitorAllApps = true)
        )

        assertEquals(1, ai.calls)
        assertTrue(decision is NotificationDecision.SaveTransaction)
        val saved = decision as NotificationDecision.SaveTransaction
        assertTrue(saved.parsedByAi)
        assertEquals(4500L, saved.transaction.amountInCents)
        assertEquals(TransactionType.EXPENSE, saved.transaction.type)
        assertEquals("Alex", saved.transaction.merchant)
    }

    @Test
    fun unknownAppIgnoredWhenMonitorAllAppsDisabled() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val processor = NotificationProcessor(ai)

        val decision = processor.process(
            sourcePackage = "com.venmo",
            title = "Venmo",
            text = "You paid Alex $45.00",
            settings = settings(monitorAllApps = false)
        )

        assertEquals(NotificationDecision.Ignore, decision)
        assertEquals(0, ai.calls)
    }

    @Test
    fun verificationCodeAndChatNoise_areIgnoredWithoutCallingAi() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val processor = NotificationProcessor(ai)

        val otpDecision = processor.process(
            sourcePackage = "com.infonow.bofa",
            title = "Bank of America",
            text = "Your verification code is 482931 for $0.00.",
            settings = settings()
        )
        assertEquals(NotificationDecision.Ignore, otpDecision)

        val chatDecision = processor.process(
            sourcePackage = "com.whatsapp",
            title = "Sam",
            text = "That jacket costs $25.00.",
            settings = settings()
        )
        assertEquals(NotificationDecision.Ignore, chatDecision)
        assertEquals(0, ai.calls)
    }

    @Test
    fun unrecognizedAlertWithoutApiKey_savesForManualReview() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val processor = NotificationProcessor(ai)

        val decision = processor.process(
            sourcePackage = "com.infonow.bofa",
            title = "Bank of America",
            text = "Account activity debit $32.10 at Trader Joes",
            settings = settings(apiKey = "")
        )

        assertTrue(decision is NotificationDecision.SaveForReview)
        assertEquals(0, ai.calls)
    }

    @Test
    fun ownAppNotification_isIgnored() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val decision = NotificationProcessor(ai).process(
            sourcePackage = BuildConfig.APPLICATION_ID,
            title = "PoMo",
            text = "Transaction summary",
            settings = settings()
        )

        assertEquals(NotificationDecision.Ignore, decision)
        assertEquals(0, ai.calls)
    }

    @Test
    fun bankOfAmericaIsHandledWhenOtherAppsAreNotMonitored() {
        val ai = FakeAiParser(GeminiParseResult.NotATransaction)
        val decision = NotificationProcessor(ai).process(
            sourcePackage = "com.infonow.bofa",
            title = "Bank of America",
            text = "Account activity debit $32.10 at Trader Joes",
            settings = settings(monitorAllApps = false)
        )

        assertEquals(NotificationDecision.Ignore, decision)
        assertEquals(1, ai.calls)
    }
}
