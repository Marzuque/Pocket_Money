package com.example.pocketmoney.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "transactions",
    indices = [
        Index(
            value = ["notificationKey"],
            unique = true
        )
    ]
)
data class TransactionEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val amountInCents: Long,

    val currency: String = "USD",

    val type: String,

    val merchant: String?,

    val sourcePackage: String,

    val timestamp: Long,

    val notificationKey: String
)