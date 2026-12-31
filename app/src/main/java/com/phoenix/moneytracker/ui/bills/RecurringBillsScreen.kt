package com.phoenix.moneytracker.ui.bills

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.CategoryType
import com.phoenix.moneytracker.data.local.entity.RecurringBillEntity
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.IconBadge
import com.phoenix.moneytracker.ui.util.formatPaise
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringBillsScreen(
    repo: MoneyRepository,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val bills by repo.observeRecurringBills().collectAsState(initial = emptyList())
    val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
    val allCategories by repo.observeCategories().collectAsState(initial = emptyList())
    val expenseCategories = remember(allCategories) { allCategories.filter { it.type == CategoryType.EXPENSE } }

    val currentYm = remember { YearMonth.now().toString() }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(allCategories) { allCategories.associateBy { it.id } }

    var showAddDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var dayInput by remember { mutableStateOf("1") }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(accounts, expenseCategories) {
        if (selectedAccountId == null && accounts.isNotEmpty()) selectedAccountId = accounts.first().id
        if (selectedCategoryId == null && expenseCategories.isNotEmpty()) selectedCategoryId = expenseCategories.first().id
    }

    val totalMonthlyPaise = bills.sumOf { it.amountPaise }
    val dueCount = bills.count { it.lastPaidYearMonth != currentYm }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Recurring Bills") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Bill")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Monthly Fixed Bills", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = formatPaise(totalMonthlyPaise),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(if (dueCount == 0) "All Paid" else "$dueCount Due") }
                        )
                    }
                }
            }

            if (bills.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No recurring bills yet.\nTap + to add Rent, Wi-Fi, EMI, or Subscriptions.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(bills, key = { it.id }) { bill ->
                    val isPaid = bill.lastPaidYearMonth == currentYm
                    val cat = categoryMap[bill.categoryId]
                    val acc = accountMap[bill.accountId]

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconBadge(
                                    iconKey = cat?.iconKey ?: "bolt",
                                    colorHex = cat?.colorHex ?: 0xFFC62828L
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(bill.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Due day ${bill.dayOfMonth} • ${acc?.name ?: "Account"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatPaise(bill.amountPaise),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPaid) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Paid",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paid", color = Color(0xFF2E7D32), style = MaterialTheme.typography.labelLarge)
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = {
                                            scope.launch {
                                                repo.payRecurringBill(bill, currentYm)
                                                snackbarHostState.showSnackbar("Logged ${bill.name} (${formatPaise(bill.amountPaise)})")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Pay Now")
                                    }
                                }
                                IconButton(onClick = {
                                    scope.launch { repo.deleteRecurringBillById(bill.id) }
                                }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Bill",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var accExpanded by remember { mutableStateOf(false) }
        var catExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Recurring Bill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Bill Name (e.g., Rent, Fiber Wi-Fi)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it },
                            label = { Text("Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = dayInput,
                            onValueChange = { dayInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Day (1-28)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Box {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth().clickable { accExpanded = true }
                        ) {
                            Text(
                                text = "Account: ${accountMap[selectedAccountId]?.name ?: "Select"}",
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        DropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc.name) },
                                    onClick = { selectedAccountId = acc.id; accExpanded = false }
                                )
                            }
                        }
                    }

                    Box {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth().clickable { catExpanded = true }
                        ) {
                            Text(
                                text = "Category: ${categoryMap[selectedCategoryId]?.name ?: "Select"}",
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            expenseCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = { selectedCategoryId = cat.id; catExpanded = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = nameInput.trim()
                    val paise = amountInput.toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
                    val day = (dayInput.toIntOrNull() ?: 1).coerceIn(1, 28)
                    val accId = selectedAccountId
                    val catId = selectedCategoryId
                    if (trimmed.isNotEmpty() && paise > 0L && accId != null && catId != null) {
                        scope.launch {
                            repo.saveRecurringBill(
                                RecurringBillEntity(
                                    name = trimmed,
                                    amountPaise = paise,
                                    accountId = accId,
                                    categoryId = catId,
                                    dayOfMonth = day
                                )
                            )
                            nameInput = ""
                            amountInput = ""
                            dayInput = "1"
                            showAddDialog = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
