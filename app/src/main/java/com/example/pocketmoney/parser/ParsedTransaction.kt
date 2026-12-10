package com.example.pocketmoney.parser

data class ParsedTransaction(
    val amountInCents: Long,
    val currency: String,
    val type: TransactionType,
    val merchant: String?,
    val accountLastFour: String? = null,
    val confidence: Int = 100
)