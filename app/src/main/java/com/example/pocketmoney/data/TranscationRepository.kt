package com.example.pocketmoney.data

import com.example.pocketmoney.data.local.TransactionDao
import com.example.pocketmoney.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val transactionDao: TransactionDao
) {

    val transactions: Flow<List<TransactionEntity>> =
        transactionDao.observeAll()

    val totalExpenses: Flow<Long> =
        transactionDao.observeTotalExpenses()

    val totalIncome: Flow<Long> =
        transactionDao.observeTotalIncome()

    suspend fun insert(
        transaction: TransactionEntity
    ): Long {
        return transactionDao.insert(transaction)
    }

    suspend fun insertAll(
        transactions: List<TransactionEntity>
    ): List<Long> {
        return transactionDao.insertAll(transactions)
    }

    suspend fun getAllOnce(): List<TransactionEntity> {
        return transactionDao.getAllOnce()
    }

    suspend fun delete(
        transaction: TransactionEntity
    ) {
        transactionDao.delete(transaction)
    }

    suspend fun update(
        transaction: TransactionEntity
    ) {
        transactionDao.update(transaction)
    }

    suspend fun deleteAll() {
        transactionDao.deleteAll()
    }
}