package com.example.pocketmoney.parser

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER,
    PAYMENT,
    REFUND,
    ATM_WITHDRAWAL,
    FEE,
    DECLINED,
    UNKNOWN
}