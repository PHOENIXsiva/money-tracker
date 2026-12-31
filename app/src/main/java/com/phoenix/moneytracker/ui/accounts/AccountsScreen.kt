package com.phoenix.moneytracker.ui.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.dao.AccountWithBalance
import com.phoenix.moneytracker.data.local.entity.AccountEntity
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.AppIcons
import com.phoenix.moneytracker.ui.util.IconAndColorPicker
import com.phoenix.moneytracker.ui.util.IconBadge
import com.phoenix.moneytracker.ui.util.formatPaise
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun AccountsScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
    val totalBal = accounts.sumOf { it.currentBalancePaise }

    var showDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountWithBalance?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var initialBalInput by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("wallet") }
    var colorHex by remember { mutableStateOf(0xFF1565C0L) }

    fun openCreate() {
        editingAccount = null
        nameInput = ""
        initialBalInput = ""
        iconKey = "wallet"
        colorHex = 0xFF1565C0L
        showDialog = true
    }

    fun openEdit(acc: AccountWithBalance) {
        editingAccount = acc
        nameInput = acc.name
        iconKey = acc.iconKey
        colorHex = acc.colorHex
        initialBalInput = if (acc.initialBalancePaise == 0L) {
            ""
        } else if (acc.initialBalancePaise % 100L == 0L) {
            (acc.initialBalancePaise / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", acc.initialBalancePaise / 100.0)
        }
        showDialog = true
    }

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

        item {
            Text(
                text = "Tap an account to edit its icon, name, or starting balance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(accounts, key = { it.id }) { acc ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { openEdit(acc) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(iconKey = acc.iconKey, colorHex = acc.colorHex)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(acc.name, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Starting: ${formatPaise(acc.initialBalancePaise)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatPaise(acc.currentBalancePaise), fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Account",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { openCreate() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add New Account")
            }
        }
    }

    if (showDialog) {
        val currentEdit = editingAccount
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (currentEdit == null) "New Account" else "Edit Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Account Name (e.g., Cash, SBI UPI)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = initialBalInput,
                        onValueChange = { initialBalInput = it },
                        label = { Text("Starting Balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Text("Icon & Color", style = MaterialTheme.typography.labelMedium)
                    IconAndColorPicker(
                        icons = AppIcons.accountIcons,
                        selectedIconKey = iconKey,
                        selectedColorHex = colorHex,
                        onIconSelect = { iconKey = it },
                        onColorSelect = { colorHex = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        val initPaise = initialBalInput.trim().toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
                        scope.launch {
                            if (currentEdit == null) {
                                repo.saveAccount(
                                    AccountEntity(
                                        name = trimmed,
                                        initialBalancePaise = initPaise,
                                        iconKey = iconKey,
                                        colorHex = colorHex
                                    )
                                )
                            } else {
                                val existing = repo.getAccountById(currentEdit.id)
                                if (existing != null) {
                                    repo.saveAccount(
                                        existing.copy(
                                            name = trimmed,
                                            initialBalancePaise = initPaise,
                                            iconKey = iconKey,
                                            colorHex = colorHex
                                        )
                                    )
                                }
                            }
                            showDialog = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            }
        )
    }
}
