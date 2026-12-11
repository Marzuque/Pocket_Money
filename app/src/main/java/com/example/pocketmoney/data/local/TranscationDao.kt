package com.example.pocketmoney.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<TransactionEntity>): List<Long>

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query(
        """
        SELECT * FROM transactions
        ORDER BY timestamp DESC
        """
    )
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        ORDER BY timestamp DESC
        """
    )
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query(
        """
        SELECT COALESCE(SUM(amountInCents), 0)
        FROM transactions
        WHERE type = 'EXPENSE'
        """
    )
    fun observeTotalExpenses(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amountInCents), 0)
        FROM transactions
        WHERE type = 'INCOME'
        """
    )
    fun observeTotalIncome(): Flow<Long>

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}