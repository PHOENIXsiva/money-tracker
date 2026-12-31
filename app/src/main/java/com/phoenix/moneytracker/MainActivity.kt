package com.phoenix.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.phoenix.moneytracker.data.backup.BackupManager
import com.phoenix.moneytracker.ui.accounts.AccountsScreen
import com.phoenix.moneytracker.ui.analysis.AnalysisScreen
import com.phoenix.moneytracker.ui.bills.RecurringBillsScreen
import com.phoenix.moneytracker.ui.budgets.BudgetsScreen
import com.phoenix.moneytracker.ui.categories.CategoriesScreen
import com.phoenix.moneytracker.ui.entry.AddEditRecordScreen
import com.phoenix.moneytracker.ui.records.RecordsScreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class AppTab(val label: String, val icon: ImageVector) {
    RECORDS("Records", Icons.Default.ReceiptLong),
    ANALYSIS("Analysis", Icons.Default.PieChart),
    BUDGETS("Budgets", Icons.Default.Savings),
    ACCOUNTS("Accounts", Icons.Default.AccountBalanceWallet),
    CATEGORIES("Categories", Icons.Default.Category)
}

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as MoneyTrackerApp).repository

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("money_tracker_prefs", MODE_PRIVATE) }
            val systemDark = isSystemInDarkTheme()
            var darkMode by remember {
                mutableStateOf(
                    if (prefs.contains("dark_mode")) prefs.getBoolean("dark_mode", false) else systemDark
                )
            }

            MaterialTheme(
                colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()
            ) {
                val scope = rememberCoroutineScope()
                val snackbarHostState = remember { SnackbarHostState() }

                var currentTab by remember { mutableStateOf(AppTab.RECORDS) }
                var showAddEditRecord by remember { mutableStateOf(false) }
                var showRecurringBills by remember { mutableStateOf(false) }
                var editingRecordId by remember { mutableStateOf<Long?>(null) }
                var showDataMenu by remember { mutableStateOf(false) }
                var showRestoreConfirm by remember { mutableStateOf(false) }

                val todayTag = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }

                val csvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv")
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            runCatching { BackupManager.exportCsv(context, uri, repo) }
                                .onSuccess { count -> snackbarHostState.showSnackbar("Exported $count records to CSV") }
                                .onFailure { e -> snackbarHostState.showSnackbar("CSV export failed: ${e.message}") }
                        }
                    }
                }

                val backupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            runCatching { BackupManager.exportJsonBackup(context, uri, repo) }
                                .onSuccess { s ->
                                    snackbarHostState.showSnackbar("Backup saved (${s.transactions} records, ${s.accounts} accounts)")
                                }
                                .onFailure { e -> snackbarHostState.showSnackbar("Backup failed: ${e.message}") }
                        }
                    }
                }

                val restoreLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            runCatching { BackupManager.restoreJsonBackup(context, uri, repo) }
                                .onSuccess { s ->
                                    snackbarHostState.showSnackbar("Restored ${s.transactions} records & ${s.accounts} accounts")
                                }
                                .onFailure { e -> snackbarHostState.showSnackbar("Restore failed: ${e.message}") }
                        }
                    }
                }

                when {
                    showAddEditRecord -> {
                        AddEditRecordScreen(
                            repo = repo,
                            editingRecordId = editingRecordId,
                            onDone = {
                                showAddEditRecord = false
                                editingRecordId = null
                            }
                        )
                    }
                    showRecurringBills -> {
                        RecurringBillsScreen(
                            repo = repo,
                            onClose = { showRecurringBills = false }
                        )
                    }
                    else -> {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = { Text(currentTab.label) },
                                    actions = {
                                        IconButton(onClick = { showRecurringBills = true }) {
                                            Icon(Icons.Default.EventRepeat, contentDescription = "Recurring Bills")
                                        }
                                        IconButton(onClick = {
                                            darkMode = !darkMode
                                            prefs.edit().putBoolean("dark_mode", darkMode).apply()
                                        }) {
                                            Icon(
                                                imageVector = if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                contentDescription = "Toggle Theme"
                                            )
                                        }
                                        IconButton(onClick = { showDataMenu = true }) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "Data & Backup")
                                        }
                                        DropdownMenu(
                                            expanded = showDataMenu,
                                            onDismissRequest = { showDataMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Export CSV (.csv)") },
                                                leadingIcon = { Icon(Icons.Default.TableChart, contentDescription = null) },
                                                onClick = {
                                                    showDataMenu = false
                                                    csvLauncher.launch("MoneyTracker_Export_$todayTag.csv")
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Backup Data (.json)") },
                                                leadingIcon = { Icon(Icons.Default.SaveAlt, contentDescription = null) },
                                                onClick = {
                                                    showDataMenu = false
                                                    backupLauncher.launch("MoneyTracker_Backup_$todayTag.json")
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Restore Backup (.json)") },
                                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                                onClick = {
                                                    showDataMenu = false
                                                    showRestoreConfirm = true
                                                }
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                NavigationBar {
                                    AppTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentTab == tab,
                                            onClick = { currentTab = tab },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, maxLines = 1) }
                                        )
                                    }
                                }
                            },
                            floatingActionButton = {
                                if (currentTab == AppTab.RECORDS || currentTab == AppTab.ACCOUNTS) {
                                    FloatingActionButton(onClick = {
                                        editingRecordId = null
                                        showAddEditRecord = true
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add Record")
                                    }
                                }
                            }
                        ) { innerPadding ->
                            val mod = Modifier.padding(innerPadding)
                            when (currentTab) {
                                AppTab.RECORDS -> RecordsScreen(
                                    repo = repo,
                                    onEditRecord = { id ->
                                        editingRecordId = id
                                        showAddEditRecord = true
                                    },
                                    modifier = mod
                                )
                                AppTab.ANALYSIS -> AnalysisScreen(repo, mod)
                                AppTab.BUDGETS -> BudgetsScreen(repo, mod)
                                AppTab.ACCOUNTS -> AccountsScreen(repo, mod)
                                AppTab.CATEGORIES -> CategoriesScreen(repo, mod)
                            }
                        }
                    }
                }

                if (showRestoreConfirm) {
                    AlertDialog(
                        onDismissRequest = { showRestoreConfirm = false },
                        title = { Text("Restore Local Backup?") },
                        text = { Text("This replaces your current accounts, categories, budgets, and records with the selected backup file.") },
                        confirmButton = {
                            TextButton(onClick = {
                                showRestoreConfirm = false
                                restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }) { Text("Choose File") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRestoreConfirm = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}
