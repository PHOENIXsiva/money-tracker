package com.phoenix.moneytracker.ui.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.dao.TransactionWithDetails
import com.phoenix.moneytracker.data.local.entity.TransactionType
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.*
import kotlinx.coroutines.launch
import java.time.YearMonth

@Composable
fun RecordsScreen(
    repo: MoneyRepository,
    onEditRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRecord by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val (startMillis, endMillis) = remember(activeMonth) { monthBounds(activeMonth) }
    val records by repo.observeTransactions(startMillis, endMillis, searchQuery)
        .collectAsState(initial = emptyList())

    val totalExpense = remember(records) {
        records.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
    }
    val totalIncome = remember(records) {
        records.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
    }
    val netTotal = totalIncome - totalExpense
    val grouped = remember(records) { records.groupBy { timestampToLocalDate(it.timestamp) } }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeMonth = activeMonth.minusMonths(1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = formatYearMonth(activeMonth),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { activeMonth = activeMonth.plusMonths(1) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                }
            }
            IconButton(onClick = {
                searchVisible = !searchVisible
                if (!searchVisible) searchQuery = ""
            }) {
                Icon(
                    imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = "Search"
                )
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search note, category, or account...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SummaryItem("EXPENSE", formatPaise(totalExpense), Color(0xFFE53935))
                SummaryItem("INCOME", formatPaise(totalIncome), Color(0xFF43A047))
                SummaryItem("TOTAL", formatPaise(netTotal), MaterialTheme.colorScheme.onSurface)
            }
        }

        if (records.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No records for ${formatYearMonth(activeMonth)}.\nTap + to add your first entry.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                grouped.forEach { (date, dayRecords) ->
                    item(key = "header_$date") {
                        Text(
                            text = formatDateHeader(date),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(dayRecords, key = { it.id }) { tx ->
                        val title = when (tx.type) {
                            TransactionType.TRANSFER -> "${tx.accountName} → ${tx.toAccountName ?: ""}"
                            else -> tx.categoryName ?: "Uncategorized"
                        }
                        val subtitle = buildString {
                            append(if (tx.type == TransactionType.TRANSFER) "Transfer" else tx.accountName)
                            if (tx.note.isNotBlank()) append(" • ${tx.note}")
                        }
                        val amountColor = when (tx.type) {
                            TransactionType.EXPENSE -> Color(0xFFE53935)
                            TransactionType.INCOME -> Color(0xFF43A047)
                            TransactionType.TRANSFER -> Color(0xFF1E88E5)
                        }
                        val amountPrefix = when (tx.type) {
                            TransactionType.EXPENSE -> "-"
                            TransactionType.INCOME -> "+"
                            TransactionType.TRANSFER -> ""
                        }

                        ListItem(
                            leadingContent = {
                                if (tx.type == TransactionType.TRANSFER) {
                                    IconBadge(
                                        iconKey = null,
                                        colorHex = 0xFF1565C0L,
                                        overrideVector = Icons.Default.SwapHoriz
                                    )
                                } else {
                                    IconBadge(
                                        iconKey = tx.categoryIcon,
                                        colorHex = tx.categoryColor ?: 0xFF607D8BL
                                    )
                                }
                            },
                            headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
                            supportingContent = { Text(subtitle, maxLines = 1) },
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$amountPrefix${formatPaise(tx.amountPaise)}",
                                        color = amountColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formatTime(tx.timestamp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            },
                            modifier = Modifier.clickable { selectedRecord = tx }
                        )
                        HorizontalDivider(thickness = 0.5.dp)
                    }
                }
            }
        }
    }

    selectedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { selectedRecord = null },
            title = { Text(rec.categoryName ?: "Transfer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Amount: ${formatPaise(rec.amountPaise)}", fontWeight = FontWeight.Bold)
                    Text("Account: ${rec.accountName}" + (rec.toAccountName?.let { " → $it" } ?: ""))
                    if (rec.note.isNotBlank()) Text("Note: ${rec.note}")
                    Text("Time: ${formatDateHeader(timestampToLocalDate(rec.timestamp))}, ${formatTime(rec.timestamp)}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = rec.id
                    selectedRecord = null
                    onEditRecord(id)
                }) { Text("Edit") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            repo.getTransactionById(rec.id)?.let { orig ->
                                repo.saveTransaction(orig.copy(id = 0, timestamp = System.currentTimeMillis()))
                            }
                            selectedRecord = null
                        }
                    }) { Text("Duplicate") }
                    TextButton(
                        onClick = {
                            scope.launch {
                                repo.deleteTransactionById(rec.id)
                                selectedRecord = null
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                }
            }
        )
    }
}

@Composable
private fun SummaryItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}
