package com.phoenix.moneytracker.data.repository

import androidx.room.withTransaction
import com.phoenix.moneytracker.data.local.AppDatabase
import com.phoenix.moneytracker.data.local.entity.*

class MoneyRepository(private val db: AppDatabase) {
    fun observeTransactions(startMillis: Long, endMillis: Long, query: String = "") =
        db.transactionDao().observeTransactions(startMillis, endMillis, query)

    fun observeAccountsWithBalances() = db.transactionDao().observeAccountsWithBalances()
    fun observeCategories() = db.categoryDao().observeAll()
    fun observeBudgets(yearMonth: String) = db.budgetDao().observeByMonth(yearMonth)

    suspend fun getAccountById(id: Long) = db.accountDao().getById(id)
    suspend fun getTransactionById(id: Long) = db.transactionDao().getById(id)
    suspend fun saveTransaction(tx: TransactionEntity) = db.transactionDao().upsert(tx)
    suspend fun deleteTransactionById(id: Long) = db.transactionDao().deleteById(id)

    suspend fun saveAccount(account: AccountEntity) = db.accountDao().upsert(account)
    suspend fun saveCategory(category: CategoryEntity) = db.categoryDao().upsert(category)
    suspend fun saveBudget(budget: BudgetEntity) = db.budgetDao().upsert(budget)
    suspend fun deleteBudgetById(id: Long) = db.budgetDao().deleteById(id)

    suspend fun getAllAccountsOnce() = db.accountDao().getAllOnce()
    suspend fun getAllCategoriesOnce() = db.categoryDao().getAllOnce()
    suspend fun getAllTransactionsOnce() = db.transactionDao().getAllOnce()
    suspend fun getAllTransactionsWithDetailsOnce() = db.transactionDao().getAllWithDetailsOnce()
    suspend fun getAllBudgetsOnce() = db.budgetDao().getAllOnce()

    suspend fun restoreAll(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>
    ) {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.categoryDao().deleteAll()
            db.accountDao().deleteAll()

            db.accountDao().insertAllReplace(accounts)
            db.categoryDao().insertAllReplace(categories)
            db.transactionDao().insertAllReplace(transactions)
            db.budgetDao().insertAllReplace(budgets)
        }
    }
}
