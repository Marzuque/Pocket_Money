package com.example.pocketmoney.data

import com.example.pocketmoney.data.local.UnrecognizedNotificationDao
import com.example.pocketmoney.data.local.UnrecognizedNotificationEntity
import kotlinx.coroutines.flow.Flow

class UnrecognizedNotificationRepository(
    private val dao: UnrecognizedNotificationDao
) {

    val notifications:
            Flow<List<UnrecognizedNotificationEntity>> =
        dao.observeAll()

    val count: Flow<Int> =
        dao.observeCount()

    suspend fun insert(
        notification: UnrecognizedNotificationEntity
    ): Long {
        return dao.insert(notification)
    }

    suspend fun delete(
        notification: UnrecognizedNotificationEntity
    ) {
        dao.delete(notification)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }
}