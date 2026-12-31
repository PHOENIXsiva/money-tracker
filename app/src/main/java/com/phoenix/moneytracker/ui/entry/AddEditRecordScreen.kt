package com.phoenix.moneytracker.ui.entry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoenix.moneytracker.data.local.dao.AccountWithBalance
import com.phoenix.moneytracker.data.local.entity.*
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.components.CalculatorKeypad
import com.phoenix.moneytracker.ui.util.evaluateToPaise
import com.phoenix.moneytracker.ui.util.formatPaise
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRecordScreen(
    repo: MoneyRepository,
    editingRecordId: Long? = null,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
    val allCategories by repo.observeCategories().collectAsState(initial = emptyList())

    var isInitializing by remember(editingRecordId) { mutableStateOf(editingRecordId != null) }
    var originalTimestamp by remember(editingRecordId) { mutableStateOf<Long?>(null) }
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedToAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf("") }
    var expression by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showAccountPicker by remember { mutableStateOf(false) }
    var showToAccountPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    LaunchedEffect(editingRecordId) {
        if (editingRecordId != null) {
            repo.getTransactionById(editingRecordId)?.let { existing ->
                txType = existing.type
                selectedAccountId = existing.accountId
                selectedToAccountId = existing.toAccountId
                selectedCategoryId = existing.categoryId
                note = existing.note
                originalTimestamp = existing.timestamp
                expression = if (existing.amountPaise % 100L == 0L) {
                    (existing.amountPaise / 100L).toString()
                } else {
                    String.format(Locale.US, "%.2f", existing.amountPaise / 100.0)
                }
            }
            isInitializing = false
        }
    }

    val filteredCategories = remember(allCategories, txType) {
        val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        allCategories.filter { it.type == catType }
    }

    LaunchedEffect(accounts, isInitializing) {
        if (!isInitializing && accounts.isNotEmpty()) {
            if (selectedAccountId == null) selectedAccountId = accounts.first().id
            if (selectedToAccountId == null && accounts.size > 1) {
                selectedToAccountId = accounts.firstOrNull { it.id != selectedAccountId }?.id ?: accounts[1].id
            }
        }
    }

    LaunchedEffect(filteredCategories, isInitializing) {
        if (!isInitializing && filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }

    val selectedAccount = accounts.find { it.id == selectedAccountId }
    val selectedToAccount = accounts.find { it.id == selectedToAccountId }
    val selectedCategory = filteredCategories.find { it.id == selectedCategoryId }
    val evaluatedPaise = remember(expression) { evaluateToPaise(expression) }

    fun saveRecord() {
        val amount = evaluateToPaise(expression)
        val accId = selectedAccountId
        if (amount == null || amount <= 0L) {
            errorMsg = "Enter a valid amount"
            return
        }
        if (accId == null) {
            errorMsg = "Select an account"
            return
        }
        if (txType == TransactionType.TRANSFER) {
            if (selectedToAccountId == null || selectedToAccountId == accId) {
                errorMsg = "Select a different destination account"
                return
            }
        } else if (selectedCategoryId == null) {
            errorMsg = "Select a category"
            return
        }

        scope.launch {
            repo.saveTransaction(
                TransactionEntity(
                    id = editingRecordId ?: 0L,
                    type = txType,
                    amountPaise = amount,
                    accountId = accId,
                    toAccountId = if (txType == TransactionType.TRANSFER) selectedToAccountId else null,
                    categoryId = if (txType == TransactionType.TRANSFER) null else selectedCategoryId,
                    note = note.trim(),
                    timestamp = originalTimestamp ?: System.currentTimeMillis()
                )
            )
            onDone()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editingRecordId != null) "Edit Record" else "Add Record") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    IconButton(onClick = { saveRecord() }) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = txType == type,
                            onClick = {
                                txType = type
                                errorMsg = null
                            },
                            label = {
                                Text(
                                    text = type.name.lowercase().replaceFirstChar { it.uppercase() },
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedCard(
                        modifier = Modifier.weight(1f).clickable { showAccountPicker = true }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = selectedAccount?.name ?: "Select",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (txType == TransactionType.TRANSFER) {
                        OutlinedCard(
                            modifier = Modifier.weight(1f).clickable { showToAccountPicker = true }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("To Account", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = selectedToAccount?.name ?: "Select",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        OutlinedCard(
                            modifier = Modifier.weight(1f).clickable { showCategoryPicker = true }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Category", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = selectedCategory?.name ?: "Select",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Add note (e.g., Lunch, Petrol, Rent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (expression.isEmpty()) "₹0" else expression,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (expression.any { it in listOf('+', '-', '×', '÷') } && evaluatedPaise != null) {
                            Text(
                                text = "= ${formatPaise(evaluatedPaise)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (errorMsg != null) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            CalculatorKeypad(
                onKey = { key ->
                    errorMsg = null
                    val ops = listOf("+", "-", "×", "÷")
                    if (key in ops) {
                        if (expression.isNotEmpty() && expression.last().toString() !in ops) {
                            expression += key
                        }
                    } else {
                        expression += key
                    }
                },
                onClear = {
                    expression = ""
                    errorMsg = null
                },
                onBackspace = {
                    if (expression.isNotEmpty()) expression = expression.dropLast(1)
                },
                onEvaluate = {
                    val res = evaluateToPaise(expression)
                    if (res != null) {
                        val rupees = res / 100.0
                        expression = if (res % 100L == 0L) (res / 100L).toString() else String.format(Locale.US, "%.2f", rupees)
                    }
                },
                onSave = { saveRecord() }
            )
        }
    }

    if (showAccountPicker) {
        AccountPickerDialog(
            title = "Select Account",
            accounts = accounts,
            onSelect = { selectedAccountId = it.id; showAccountPicker = false },
            onDismiss = { showAccountPicker = false }
        )
    }

    if (showToAccountPicker) {
        AccountPickerDialog(
            title = "Transfer To",
            accounts = accounts,
            onSelect = { selectedToAccountId = it.id; showToAccountPicker = false },
            onDismiss = { showToAccountPicker = false }
        )
    }

    if (showCategoryPicker) {
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("Select Category") },
            text = {
                LazyColumn {
                    items(filteredCategories) { cat ->
                        ListItem(
                            headlineContent = { Text(cat.name) },
                            modifier = Modifier.clickable {
                                selectedCategoryId = cat.id
                                showCategoryPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AccountPickerDialog(
    title: String,
    accounts: List<AccountWithBalance>,
    onSelect: (AccountWithBalance) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(accounts) { acc ->
                    ListItem(
                        headlineContent = { Text(acc.name) },
                        trailingContent = { Text(formatPaise(acc.currentBalancePaise)) },
                        modifier = Modifier.clickable { onSelect(acc) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
