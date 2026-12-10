package com.example.pocketmoney.parser

object NotificationSanitizer {

    private val verificationCodePattern = Regex(
        pattern = """\b\d{5,8}\b"""
    )

    private val longNumberPattern = Regex(
        pattern = """\b\d{9,19}\b"""
    )

    private val spacedCardPattern = Regex(
        pattern = """\b(?:\d[ -]?){12,19}\b"""
    )

    fun sanitize(
        text: String?
    ): String? {
        if (text.isNullOrBlank()) {
            return null
        }

        return text
            .replace(
                spacedCardPattern,
                "[REDACTED_NUMBER]"
            )
            .replace(
                longNumberPattern,
                "[REDACTED_NUMBER]"
            )
            .replace(
                verificationCodePattern,
                "[REDACTED_CODE]"
            )
            .take(500)
    }
}