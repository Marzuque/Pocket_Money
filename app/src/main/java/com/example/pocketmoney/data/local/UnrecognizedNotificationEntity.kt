package com.example.pocketmoney.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "unrecognized_notifications",
    indices = [
        Index(
            value = ["notificationKey"],
            unique = true
        )
    ]
)
data class UnrecognizedNotificationEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val sourcePackage: String,

    val title: String?,

    val sanitizedText: String?,

    val timestamp: Long,

    val notificationKey: String
)