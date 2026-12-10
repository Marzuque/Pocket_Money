package com.example.pocketmoney.parser

object TransactionParser {

    fun parse(
        sourcePackage: String,
        title: String?,
        text: String?
    ): ParsedTransaction? {

        val fullText = listOfNotNull(title, text)
            .joinToString(" ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        if (fullText.isBlank()) {
            return null
        }

        return when (sourcePackage) {
            "com.wf.wellsfargomobile" ->
                BankParsers.parseWellsFargo(fullText)

            "com.chase.sig.android" ->
                BankParsers.parseChase(fullText)

            "com.citi.citimobile" ->
                BankParsers.parseCiti(fullText)

            "com.discoverfinancial.mobile" ->
                BankParsers.parseDiscover(fullText)

            "com.konylabs.capitalone" ->
                BankParsers.parseCapitalOne(fullText)

            "com.onedebit.chime" ->
                BankParsers.parseChime(fullText)

            "com.americanexpress.android.acctsvcs.us" ->
                BankParsers.parseAmericanExpress(fullText)

            // SMS apps may contain alerts from any bank
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging" ->
                BankParsers.parseGenericSms(fullText)

            else -> null
        }
    }
}