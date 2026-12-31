package com.phoenix.moneytracker.ui.accounts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.AccountEntity
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.formatPaise
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun AccountsScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
    val totalBal = accounts.sumOf { it.currentBalancePaise }

    var showAddDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var initialBalInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("All Accounts Balance", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = formatPaise(totalBal),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items(accounts, key = { it.id }) { acc ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(acc.name, fontWeight = FontWeight.Medium)
                    Text(formatPaise(acc.currentBalancePaise), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add New Account")
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Account Name (e.g., SBI, GPay)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = initialBalInput,
                        onValueChange = { initialBalInput = it },
                        label = { Text("Initial Balance (₹, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        val initPaise = initialBalInput.toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
                        scope.launch {
                            repo.saveAccount(
                                AccountEntity(
                                    name = trimmed,
                                    initialBalancePaise = initPaise,
                                    iconKey = "wallet",
                                    colorHex = 0xFF1565C0
                                )
                            )
                            nameInput = ""
                            initialBalInput = ""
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
