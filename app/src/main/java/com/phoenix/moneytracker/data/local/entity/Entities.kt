package com.phoenix.moneytracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType { EXPENSE, INCOME, TRANSFER }
enum class CategoryType { EXPENSE, INCOME }

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val initialBalancePaise: Long = 0L,
    val iconKey: String = "wallet",
    val colorHex: Long = 0xFF2E7D32,
    val isArchived: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: CategoryType,
    val iconKey: String = "tag",
    val colorHex: Long = 0xFF607D8B,
    val isArchived: Boolean = false
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amountPaise: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val receiptUri: String? = null
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val yearMonth: String,
    val limitPaise: Long
)

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountPaise: Long,
    val accountId: Long,
    val categoryId: Long,
    val dayOfMonth: Int = 1,
    val lastPaidYearMonth: String? = null
)
