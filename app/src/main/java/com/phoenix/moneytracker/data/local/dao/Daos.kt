package com.phoenix.moneytracker.data.local.dao

import androidx.room.*
import com.phoenix.moneytracker.data.local.entity.*
import kotlinx.coroutines.flow.Flow

data class TransactionWithDetails(
    val id: Long,
    val type: TransactionType,
    val amountPaise: Long,
    val note: String,
    val timestamp: Long,
    val accountName: String,
    val toAccountName: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryIcon: String?,
    val categoryColor: Long?
)

data class AccountWithBalance(
    val id: Long,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val currentBalancePaise: Long
)

@Dao
interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY id ASC")
    fun observeAll(): Flow<List<AccountEntity>>
}

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>
}

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth")
    fun observeByMonth(yearMonth: String): Flow<List<BudgetEntity>>
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity): Long

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("""
        SELECT t.id, t.type, t.amountPaise, t.note, t.timestamp,
               a.name AS accountName, ta.name AS toAccountName,
               t.categoryId AS categoryId,
               c.name AS categoryName, c.iconKey AS categoryIcon, c.colorHex AS categoryColor
        FROM transactions t
        INNER JOIN accounts a ON t.accountId = a.id
        LEFT JOIN accounts ta ON t.toAccountId = ta.id
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE t.timestamp BETWEEN :startMillis AND :endMillis
          AND (:query = '' OR t.note LIKE '%' || :query || '%' OR c.name LIKE '%' || :query || '%' OR a.name LIKE '%' || :query || '%')
        ORDER BY t.timestamp DESC
    """)
    fun observeTransactions(startMillis: Long, endMillis: Long, query: String = ""): Flow<List<TransactionWithDetails>>

    @Query("""
        SELECT a.id, a.name, a.iconKey, a.colorHex,
               a.initialBalancePaise + COALESCE(SUM(
                   CASE
                       WHEN t.type = 'INCOME' AND t.accountId = a.id THEN t.amountPaise
                       WHEN t.type = 'EXPENSE' AND t.accountId = a.id THEN -t.amountPaise
                       WHEN t.type = 'TRANSFER' AND t.accountId = a.id THEN -t.amountPaise
                       WHEN t.type = 'TRANSFER' AND t.toAccountId = a.id THEN t.amountPaise
                       ELSE 0
                   END
               ), 0) AS currentBalancePaise
        FROM accounts a
        LEFT JOIN transactions t ON t.accountId = a.id OR t.toAccountId = a.id
        WHERE a.isArchived = 0
        GROUP BY a.id
    """)
    fun observeAccountsWithBalances(): Flow<List<AccountWithBalance>>
}
