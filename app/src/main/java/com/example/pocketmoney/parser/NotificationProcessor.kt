package com.example.pocketmoney.parser

import com.example.pocketmoney.BuildConfig
import com.example.pocketmoney.ai.GeminiParseResult
import com.example.pocketmoney.ai.GeminiSettings
import com.example.pocketmoney.ai.GeminiTransactionParser
import com.example.pocketmoney.ai.NotificationAiParser

sealed interface NotificationDecision {
    data class SaveTransaction(
        val transaction: ParsedTransaction,
        val parsedByAi: Boolean
    ) : NotificationDecision

    data class SaveForReview(val reason: String) : NotificationDecision

    data object Ignore : NotificationDecision
}

class NotificationProcessor(
    private val aiParser: NotificationAiParser = GeminiTransactionParser()
) {

    fun process(
        sourcePackage: String,
        title: String?,
        text: String?,
        settings: GeminiSettings
    ): NotificationDecision {
        val fullText = listOfNotNull(title, text)
            .joinToString(" ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        if (fullText.isBlank()) {
            return NotificationDecision.Ignore
        }

        if (sourcePackage in ignoredSystemPackages) {
            return NotificationDecision.Ignore
        }

        val isKnownBank = sourcePackage in knownBankPackages
        val isMessagingApp = sourcePackage in messagingPackages

        if (!isKnownBank && !isMessagingApp && !settings.monitorAllApps) {
            return NotificationDecision.Ignore
        }

        if (!isKnownBank && !FinancialNotificationFilter.looksFinancial(title, text)) {
            return NotificationDecision.Ignore
        }

        if (FinancialNotificationFilter.isNonTransactionNoise(fullText)) {
            return NotificationDecision.Ignore
        }

        // Stage 1: Fast local deterministic parser for known bank & SMS patterns
        val localParsed = TransactionParser.parse(
            sourcePackage = sourcePackage,
            title = title,
            text = text
        )
        if (localParsed != null) {
            return NotificationDecision.SaveTransaction(
                transaction = localParsed,
                parsedByAi = false
            )
        }

        // Stage 2: Gemini API fallback for unknown banks or unfamiliar formats
        if (!settings.geminiEnabled) {
            return NotificationDecision.SaveForReview("Gemini fallback is turned off")
        }
        if (!settings.hasApiKey) {
            return NotificationDecision.SaveForReview("No Gemini API key configured")
        }

        return when (
            val aiResult = aiParser.parse(
                sourcePackage = sourcePackage,
                title = title,
                text = text,
                settings = settings
            )
        ) {
            is GeminiParseResult.Parsed -> NotificationDecision.SaveTransaction(
                transaction = aiResult.transaction,
                parsedByAi = true
            )

            GeminiParseResult.NotATransaction -> NotificationDecision.Ignore

            is GeminiParseResult.NeedsReview -> NotificationDecision.SaveForReview(
                reason = aiResult.reason
            )
        }
    }

    companion object {
        val messagingPackages = setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging"
        )

        val knownBankPackages = setOf(
            "com.wf.wellsfargomobile",
            "com.chase.sig.android",
            "com.citi.citimobile",
            "com.discoverfinancial.mobile",
            "com.konylabs.capitalone",
            "com.onedebit.chime",
            "com.americanexpress.android.acctsvcs.us",
            "com.infonow.bofa"
        )

        private val ignoredSystemPackages = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            BuildConfig.APPLICATION_ID
        )
    }
}
