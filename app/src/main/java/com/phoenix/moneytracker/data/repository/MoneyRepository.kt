package com.phoenix.moneytracker.data.repository

import com.phoenix.moneytracker.data.local.AppDatabase
import com.phoenix.moneytracker.data.local.entity.TransactionEntity

class MoneyRepository(private val db: AppDatabase) {
    fun observeTransactions(startMillis: Long, endMillis: Long, query: String = "") =
        db.transactionDao().observeTransactions(startMillis, endMillis, query)

    fun observeAccountsWithBalances() = db.transactionDao().observeAccountsWithBalances()
    fun observeCategories() = db.categoryDao().observeAll()

    suspend fun saveTransaction(tx: TransactionEntity) = db.transactionDao().upsert(tx)
    suspend fun deleteTransaction(tx: TransactionEntity) = db.transactionDao().delete(tx)
}
