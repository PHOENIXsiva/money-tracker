package com.phoenix.moneytracker.data.local

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.phoenix.moneytracker.data.local.dao.*
import com.phoenix.moneytracker.data.local.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Converters {
    @TypeConverter fun fromTxType(value: TransactionType): String = value.name
    @TypeConverter fun toTxType(value: String): TransactionType = TransactionType.valueOf(value)
    @TypeConverter fun fromCatType(value: CategoryType): String = value.name
    @TypeConverter fun toCatType(value: String): CategoryType = CategoryType.valueOf(value)
}

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        RecurringBillEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringBillDao(): RecurringBillDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `lastPaidYearMonth` TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "money_tracker.db")
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedCallback(context.applicationContext))
                    .build()
                    .also { INSTANCE = it }
            }
    }

    private class SeedCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val database = getInstance(context)
                database.accountDao().insertAll(
                    listOf(
                        AccountEntity(name = "Cash", iconKey = "cash", colorHex = 0xFF2E7D32),
                        AccountEntity(name = "Bank / UPI", iconKey = "bank", colorHex = 0xFF1565C0),
                        AccountEntity(name = "Credit Card", iconKey = "card", colorHex = 0xFF6A1B9A)
                    )
                )
                database.categoryDao().insertAll(
                    listOf(
                        CategoryEntity(name = "Food", type = CategoryType.EXPENSE, iconKey = "food", colorHex = 0xFFE65100),
                        CategoryEntity(name = "Groceries", type = CategoryType.EXPENSE, iconKey = "cart", colorHex = 0xFF2E7D32),
                        CategoryEntity(name = "Transport", type = CategoryType.EXPENSE, iconKey = "bus", colorHex = 0xFF0277BD),
                        CategoryEntity(name = "Bills & Recharge", type = CategoryType.EXPENSE, iconKey = "bolt", colorHex = 0xFFC62828),
                        CategoryEntity(name = "Shopping", type = CategoryType.EXPENSE, iconKey = "bag", colorHex = 0xFFAD1457),
                        CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "salary", colorHex = 0xFF1B5E20),
                        CategoryEntity(name = "Refund / Other", type = CategoryType.INCOME, iconKey = "other", colorHex = 0xFF00695C)
                    )
                )
            }
        }
    }
}
