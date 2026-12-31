package com.phoenix.moneytracker.data.backup

import android.content.Context
import android.net.Uri
import com.phoenix.moneytracker.data.local.entity.*
import com.phoenix.moneytracker.data.repository.MoneyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BackupStats(
    val accounts: Int,
    val categories: Int,
    val transactions: Int,
    val budgets: Int
)

object BackupManager {

    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    suspend fun exportCsv(context: Context, uri: Uri, repo: MoneyRepository): Int = withContext(Dispatchers.IO) {
        val rows = repo.getAllTransactionsWithDetailsOnce()
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder()
        sb.appendLine("Date,Time,Type,Category,Account,ToAccount,Amount(INR),Note")

        rows.forEach { tx ->
            val zdt = Instant.ofEpochMilli(tx.timestamp).atZone(zone)
            val amountStr = String.format(Locale.US, "%.2f", tx.amountPaise / 100.0)
            sb.appendLine(
                listOf(
                    zdt.format(dateFmt),
                    zdt.format(timeFmt),
                    tx.type.name,
                    csvEscape(tx.categoryName ?: ""),
                    csvEscape(tx.accountName),
                    csvEscape(tx.toAccountName ?: ""),
                    amountStr,
                    csvEscape(tx.note)
                ).joinToString(",")
            )
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file")

        rows.size
    }

    suspend fun exportJsonBackup(context: Context, uri: Uri, repo: MoneyRepository): BackupStats = withContext(Dispatchers.IO) {
        val accounts = repo.getAllAccountsOnce()
        val categories = repo.getAllCategoriesOnce()
        val transactions = repo.getAllTransactionsOnce()
        val budgets = repo.getAllBudgetsOnce()
        val bills = repo.getAllRecurringBillsOnce()

        val root = JSONObject().apply {
            put("app", "MoneyTracker")
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())

            put("accounts", JSONArray().apply {
                accounts.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("initialBalancePaise", a.initialBalancePaise)
                        put("iconKey", a.iconKey)
                        put("colorHex", a.colorHex)
                        put("isArchived", a.isArchived)
                    })
                }
            })

            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("type", c.type.name)
                        put("iconKey", c.iconKey)
                        put("colorHex", c.colorHex)
                        put("isArchived", c.isArchived)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("type", t.type.name)
                        put("amountPaise", t.amountPaise)
                        put("accountId", t.accountId)
                        put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                        put("categoryId", t.categoryId ?: JSONObject.NULL)
                        put("note", t.note)
                        put("timestamp", t.timestamp)
                        put("receiptUri", t.receiptUri ?: JSONObject.NULL)
                    })
                }
            })

            put("budgets", JSONArray().apply {
                budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("categoryId", b.categoryId)
                        put("yearMonth", b.yearMonth)
                        put("limitPaise", b.limitPaise)
                    })
                }
            })

            put("recurringBills", JSONArray().apply {
                bills.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("amountPaise", r.amountPaise)
                        put("accountId", r.accountId)
                        put("categoryId", r.categoryId)
                        put("dayOfMonth", r.dayOfMonth)
                        put("lastPaidYearMonth", r.lastPaidYearMonth ?: JSONObject.NULL)
                    })
                }
            })
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open backup file")

        BackupStats(accounts.size, categories.size, transactions.size, budgets.size)
    }

    suspend fun restoreJsonBackup(context: Context, uri: Uri, repo: MoneyRepository): BackupStats = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
            ?: error("Unable to read backup file")

        val root = JSONObject(raw)
        if (root.optString("app") != "MoneyTracker") {
            error("Not a valid MoneyTracker backup file")
        }

        val accountsArr = root.getJSONArray("accounts")
        val accounts = (0 until accountsArr.length()).map { i ->
            val o = accountsArr.getJSONObject(i)
            AccountEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                initialBalancePaise = o.getLong("initialBalancePaise"),
                iconKey = o.getString("iconKey"),
                colorHex = o.getLong("colorHex"),
                isArchived = o.optBoolean("isArchived", false)
            )
        }

        val categoriesArr = root.getJSONArray("categories")
        val categories = (0 until categoriesArr.length()).map { i ->
            val o = categoriesArr.getJSONObject(i)
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = CategoryType.valueOf(o.getString("type")),
                iconKey = o.getString("iconKey"),
                colorHex = o.getLong("colorHex"),
                isArchived = o.optBoolean("isArchived", false)
            )
        }

        val txArr = root.getJSONArray("transactions")
        val transactions = (0 until txArr.length()).map { i ->
            val o = txArr.getJSONObject(i)
            TransactionEntity(
                id = o.getLong("id"),
                type = TransactionType.valueOf(o.getString("type")),
                amountPaise = o.getLong("amountPaise"),
                accountId = o.getLong("accountId"),
                toAccountId = if (o.isNull("toAccountId")) null else o.getLong("toAccountId"),
                categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                note = o.optString("note", ""),
                timestamp = o.getLong("timestamp"),
                receiptUri = if (o.isNull("receiptUri")) null else o.getString("receiptUri")
            )
        }

        val budgetsArr = root.getJSONArray("budgets")
        val budgets = (0 until budgetsArr.length()).map { i ->
            val o = budgetsArr.getJSONObject(i)
            BudgetEntity(
                id = o.getLong("id"),
                categoryId = o.getLong("categoryId"),
                yearMonth = o.getString("yearMonth"),
                limitPaise = o.getLong("limitPaise")
            )
        }

        val billsArr = root.optJSONArray("recurringBills")
        val bills = if (billsArr != null) {
            (0 until billsArr.length()).map { i ->
                val o = billsArr.getJSONObject(i)
                RecurringBillEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    amountPaise = o.getLong("amountPaise"),
                    accountId = o.getLong("accountId"),
                    categoryId = o.getLong("categoryId"),
                    dayOfMonth = o.optInt("dayOfMonth", 1),
                    lastPaidYearMonth = if (o.isNull("lastPaidYearMonth")) null else o.getString("lastPaidYearMonth")
                )
            }
        } else emptyList()

        repo.restoreAll(accounts, categories, transactions, budgets, bills)
        BackupStats(accounts.size, categories.size, transactions.size, budgets.size)
    }
}
