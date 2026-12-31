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
    fun observeRecurringBills() = db.recurringBillDao().observeAll()

    suspend fun getAccountById(id: Long) = db.accountDao().getById(id)
    suspend fun getTransactionById(id: Long) = db.transactionDao().getById(id)
    suspend fun saveTransaction(tx: TransactionEntity) = db.transactionDao().upsert(tx)
    suspend fun deleteTransactionById(id: Long) = db.transactionDao().deleteById(id)

    suspend fun saveAccount(account: AccountEntity) = db.accountDao().upsert(account)
    suspend fun saveCategory(category: CategoryEntity) = db.categoryDao().upsert(category)
    suspend fun saveBudget(budget: BudgetEntity) = db.budgetDao().upsert(budget)
    suspend fun deleteBudgetById(id: Long) = db.budgetDao().deleteById(id)

    suspend fun saveRecurringBill(bill: RecurringBillEntity) = db.recurringBillDao().upsert(bill)
    suspend fun deleteRecurringBillById(id: Long) = db.recurringBillDao().deleteById(id)

    suspend fun payRecurringBill(bill: RecurringBillEntity, yearMonth: String) {
        db.withTransaction {
            db.transactionDao().upsert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaise = bill.amountPaise,
                    accountId = bill.accountId,
                    categoryId = bill.categoryId,
                    note = "${bill.name} (Recurring)",
                    timestamp = System.currentTimeMillis()
                )
            )
            db.recurringBillDao().upsert(bill.copy(lastPaidYearMonth = yearMonth))
        }
    }

    suspend fun getAllAccountsOnce() = db.accountDao().getAllOnce()
    suspend fun getAllCategoriesOnce() = db.categoryDao().getAllOnce()
    suspend fun getAllTransactionsOnce() = db.transactionDao().getAllOnce()
    suspend fun getAllTransactionsWithDetailsOnce() = db.transactionDao().getAllWithDetailsOnce()
    suspend fun getAllBudgetsOnce() = db.budgetDao().getAllOnce()
    suspend fun getAllRecurringBillsOnce() = db.recurringBillDao().getAllOnce()

    suspend fun restoreAll(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        recurringBills: List<RecurringBillEntity> = emptyList()
    ) {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.recurringBillDao().deleteAll()
            db.categoryDao().deleteAll()
            db.accountDao().deleteAll()

            db.accountDao().insertAllReplace(accounts)
            db.categoryDao().insertAllReplace(categories)
            db.transactionDao().insertAllReplace(transactions)
            db.budgetDao().insertAllReplace(budgets)
            db.recurringBillDao().insertAllReplace(recurringBills)
        }
    }
}
