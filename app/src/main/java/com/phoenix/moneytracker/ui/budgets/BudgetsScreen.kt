package com.phoenix.moneytracker.ui.budgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.*
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.formatPaise
import com.phoenix.moneytracker.ui.util.formatYearMonth
import com.phoenix.moneytracker.ui.util.monthBounds
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.roundToLong

@Composable
fun BudgetsScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    val ymKey = activeMonth.toString() // e.g., "2026-12"

    val (startMillis, endMillis) = remember(activeMonth) { monthBounds(activeMonth) }
    val records by repo.observeTransactions(startMillis, endMillis).collectAsState(initial = emptyList())
    val allCategories by repo.observeCategories().collectAsState(initial = emptyList())
    val budgets by repo.observeBudgets(ymKey).collectAsState(initial = emptyList())

    val expenseCategories = remember(allCategories) {
        allCategories.filter { it.type == CategoryType.EXPENSE }
    }
    val spentByCategory = remember(records) {
        records
            .filter { it.type == TransactionType.EXPENSE && it.categoryId != null }
            .groupBy { it.categoryId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountPaise } }
    }
    val budgetByCategory = remember(budgets) { budgets.associateBy { it.categoryId } }

    val budgetedCats = expenseCategories.filter { budgetByCategory.containsKey(it.id) }
    val unbudgetedCats = expenseCategories.filter { !budgetByCategory.containsKey(it.id) }

    val totalLimit = budgets.sumOf { it.limitPaise }
    val totalSpentInBudgeted = budgetedCats.sumOf { spentByCategory[it.id] ?: 0L }

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var limitInput by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        // Month Switcher
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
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

        // Overall Budget Summary Header
        if (totalLimit > 0L) {
            val overallRatio = (totalSpentInBudgeted.toFloat() / totalLimit.toFloat()).coerceIn(0f, 1f)
            val isOver = totalSpentInBudgeted > totalLimit
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Monthly Budget", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${formatPaise(totalSpentInBudgeted)} / ${formatPaise(totalLimit)}",
                            color = if (isOver) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { overallRatio },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (isOver) Color(0xFFC62828) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (budgetedCats.isNotEmpty()) {
                item {
                    Text("Budgeted Categories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(budgetedCats, key = { "b_${it.id}" }) { cat ->
                    val budget = budgetByCategory[cat.id]!!
                    val spent = spentByCategory[cat.id] ?: 0L
                    val remaining = budget.limitPaise - spent
                    val ratio = if (budget.limitPaise > 0L) (spent.toFloat() / budget.limitPaise.toFloat()).coerceIn(0f, 1f) else 0f
                    val barColor = when {
                        spent > budget.limitPaise -> Color(0xFFC62828)
                        ratio >= 0.8f -> Color(0xFFEF6C00)
                        else -> Color(0xFF2E7D32)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            editingCategory = cat
                            limitInput = (budget.limitPaise / 100.0).let {
                                if (budget.limitPaise % 100L == 0L) (budget.limitPaise / 100L).toString() else "%.2f".format(it)
                            }
                        }
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (remaining >= 0) "${formatPaise(remaining)} left" else "Over by ${formatPaise(-remaining)}",
                                    color = if (remaining < 0) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(7.dp),
                                color = barColor
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Spent ${formatPaise(spent)} of ${formatPaise(budget.limitPaise)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (unbudgetedCats.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Not Budgeted This Month", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(unbudgetedCats, key = { "u_${it.id}" }) { cat ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(cat.name, fontWeight = FontWeight.Medium)
                                val spent = spentByCategory[cat.id] ?: 0L
                                if (spent > 0L) {
                                    Text("Spent: ${formatPaise(spent)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            FilledTonalButton(onClick = {
                                editingCategory = cat
                                limitInput = ""
                            }) {
                                Text("Set Budget")
                            }
                        }
                    }
                }
            }
        }
    }

    editingCategory?.let { cat ->
        val existing = budgetByCategory[cat.id]
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("Budget for ${cat.name}") },
            text = {
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    label = { Text("Monthly Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val paise = limitInput.toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
                    if (paise > 0L) {
                        scope.launch {
                            repo.saveBudget(
                                BudgetEntity(
                                    id = existing?.id ?: 0,
                                    categoryId = cat.id,
                                    yearMonth = ymKey,
                                    limitPaise = paise
                                )
                            )
                            editingCategory = null
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    repo.deleteBudgetById(existing.id)
                                    editingCategory = null
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Remove") }
                    }
                    TextButton(onClick = { editingCategory = null }) { Text("Cancel") }
                }
            }
        )
    }
}
