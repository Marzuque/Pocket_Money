package com.example.pocketmoney.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UnrecognizedNotificationDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(
        notification: UnrecognizedNotificationEntity
    ): Long

    @Delete
    suspend fun delete(
        notification: UnrecognizedNotificationEntity
    )

    @Query(
        """
        SELECT * FROM unrecognized_notifications
        ORDER BY timestamp DESC
        """
    )
    fun observeAll(): Flow<List<UnrecognizedNotificationEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM unrecognized_notifications
        """
    )
    fun observeCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*)
        FROM unrecognized_notifications
        """
    )
    suspend fun getCountOnce(): Int

    @Query(
        """
        DELETE FROM unrecognized_notifications
        """
    )
    suspend fun deleteAll()
}