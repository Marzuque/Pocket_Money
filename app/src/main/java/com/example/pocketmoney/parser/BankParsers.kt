package com.example.pocketmoney.parser

object BankParsers {

    fun parseWellsFargo(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Wells Fargo"
        )
    }

    fun parseChase(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Chase"
        )
    }

    fun parseCiti(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Citi"
        )
    }

    fun parseDiscover(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Discover"
        )
    }

    fun parseCapitalOne(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Capital One"
        )
    }

    fun parseChime(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "Chime"
        )
    }

    fun parseAmericanExpress(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = "American Express"
        )
    }

    fun parseGenericSms(
        text: String
    ): ParsedTransaction? {
        return parseUsingCommonRules(
            text = text,
            bankName = null
        )
    }

    private fun parseUsingCommonRules(
        text: String,
        bankName: String?
    ): ParsedTransaction? {

        // Ignore messages that mention money but are not transactions.
        if (shouldIgnore(text)) {
            return null
        }

        val amount = ParserUtils.extractAmountInCents(text)
            ?: return null

        val accountLastFour =
            ParserUtils.extractAccountLastFour(text)

        return when {

            isDeclined(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.DECLINED,
                merchant = extractMerchant(text),
                accountLastFour = accountLastFour,
                confidence = 95
            )

            isRefund(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.REFUND,
                merchant = extractMerchant(text),
                accountLastFour = accountLastFour,
                confidence = 95
            )

            isZelleReceived(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.INCOME,
                merchant = extractZelleParty(text),
                accountLastFour = accountLastFour,
                confidence = 95
            )

            isZelleSent(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.EXPENSE,
                merchant = extractZelleParty(text),
                accountLastFour = accountLastFour,
                confidence = 95
            )

            isAtmWithdrawal(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.ATM_WITHDRAWAL,
                merchant = extractMerchant(text) ?: "ATM",
                accountLastFour = accountLastFour,
                confidence = 95
            )

            isFee(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.FEE,
                merchant = bankName ?: "Bank fee",
                accountLastFour = accountLastFour,
                confidence = 90
            )

            isCardPayment(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.PAYMENT,
                merchant = bankName,
                accountLastFour = accountLastFour,
                confidence = 90
            )

            isTransfer(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.TRANSFER,
                merchant = extractTransferParty(text),
                accountLastFour = accountLastFour,
                confidence = 85
            )

            isIncome(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.INCOME,
                merchant = extractMerchant(text),
                accountLastFour = accountLastFour,
                confidence = 90
            )

            isExpense(text) -> ParsedTransaction(
                amountInCents = amount,
                currency = "USD",
                type = TransactionType.EXPENSE,
                merchant = extractMerchant(text),
                accountLastFour = accountLastFour,
                confidence = 90
            )

            else -> null
        }
    }

    private fun isExpense(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "purchase",
                "purchased",
                "spent",
                "charge",
                "charged",
                "transaction at",
                "card used",
                "was used",
                "debit card transaction",
                "credit card transaction",
                "authorized transaction",
                "approved transaction"
            )
        )
    }

    private fun isIncome(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "direct deposit",
                "deposit received",
                "deposit posted",
                "was deposited",
                "has been deposited",
                "credited to your account",
                "you received",
                "received $",
                "received money",
                "payment received from",
                "money received"
            )
        )
    }

    private fun isRefund(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "refund",
                "refunded",
                "credit from",
                "merchant credit",
                "returned to your card",
                "reversal",
                "reversed"
            )
        )
    }

    private fun isZelleReceived(
        text: String
    ): Boolean {
        val mentionsZelle = text.contains(
            "zelle",
            ignoreCase = true
        )

        val receivingLanguage = ParserUtils.containsAny(
            text,
            listOf(
                "you received",
                "received from",
                "received money",
                "money received",
                "sent you",
                "has sent you",
                "payment received",
                "zelle payment received"
            )
        )

        return mentionsZelle && receivingLanguage
    }

    private fun isZelleSent(
        text: String
    ): Boolean {
        val mentionsZelle = text.contains(
            "zelle",
            ignoreCase = true
        )

        val sendingLanguage = ParserUtils.containsAny(
            text,
            listOf(
                "you sent",
                "sent to",
                "sent money",
                "money sent",
                "payment sent",
                "zelle payment sent",
                "was sent to",
                "paid with zelle"
            )
        )

        return mentionsZelle && sendingLanguage
    }

    private fun isTransfer(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "transfer",
                "transferred",
                "zelle",
                "sent money",
                "received money"
            )
        )
    }

    private fun isCardPayment(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "payment received",
                "payment posted",
                "card payment",
                "credit card payment",
                "payment was applied",
                "autopay payment",
                "automatic payment"
            )
        )
    }

    private fun isAtmWithdrawal(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "atm withdrawal",
                "cash withdrawal",
                "withdrew",
                "withdrawal at"
            )
        )
    }

    private fun isFee(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "fee charged",
                "service fee",
                "monthly fee",
                "overdraft fee",
                "late fee",
                "foreign transaction fee",
                "atm fee"
            )
        )
    }

    private fun isDeclined(
        text: String
    ): Boolean {
        return ParserUtils.containsAny(
            text,
            listOf(
                "declined",
                "was not approved",
                "couldn't be completed",
                "could not be completed",
                "transaction denied"
            )
        )
    }

    private fun shouldIgnore(
        text: String
    ): Boolean {
        return FinancialNotificationFilter.isNonTransactionNoise(text)
    }

    private fun extractMerchant(
        text: String
    ): String? {
        return ParserUtils.extractMerchantAfter(
            text,
            listOf(
                "at",
                "from",
                "merchant",
                "to"
            )
        )
    }

    private fun extractTransferParty(
        text: String
    ): String? {
        return ParserUtils.extractMerchantAfter(
            text,
            listOf(
                "from",
                "to",
                "sent you"
            )
        )
    }

    private fun extractZelleParty(
        text: String
    ): String? {
        val senderBeforePattern = Regex(
            """^(.+?)\s+(?:has\s+)?sent you\s+\$""",
            RegexOption.IGNORE_CASE
        )

        val sender = senderBeforePattern
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.replaceFirst(Regex("""^zelle\s+""", RegexOption.IGNORE_CASE), "")

        if (!sender.isNullOrBlank()) {
            return sender
        }

        return ParserUtils.extractMerchantAfter(
            text,
            listOf("from", "to")
        )
    }
}