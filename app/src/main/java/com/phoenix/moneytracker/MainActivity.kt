package com.phoenix.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.phoenix.moneytracker.ui.accounts.AccountsScreen
import com.phoenix.moneytracker.ui.analysis.AnalysisScreen
import com.phoenix.moneytracker.ui.budgets.BudgetsScreen
import com.phoenix.moneytracker.ui.categories.CategoriesScreen
import com.phoenix.moneytracker.ui.entry.AddEditRecordScreen
import com.phoenix.moneytracker.ui.records.RecordsScreen

private enum class AppTab(val label: String, val icon: ImageVector) {
    RECORDS("Records", Icons.Default.ReceiptLong),
    ANALYSIS("Analysis", Icons.Default.PieChart),
    BUDGETS("Budgets", Icons.Default.Savings),
    ACCOUNTS("Accounts", Icons.Default.AccountBalanceWallet),
    CATEGORIES("Categories", Icons.Default.Category)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as MoneyTrackerApp).repository

        setContent {
            MaterialTheme {
                var currentTab by remember { mutableStateOf(AppTab.RECORDS) }
                var showAddRecord by remember { mutableStateOf(false) }

                if (showAddRecord) {
                    AddEditRecordScreen(
                        repo = repo,
                        onDone = { showAddRecord = false }
                    )
                } else {
                    Scaffold(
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
                                FloatingActionButton(onClick = { showAddRecord = true }) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Record")
                                }
                            }
                        }
                    ) { innerPadding ->
                        val mod = Modifier.padding(innerPadding)
                        when (currentTab) {
                            AppTab.RECORDS -> RecordsScreen(repo, mod)
                            AppTab.ANALYSIS -> AnalysisScreen(repo, mod)
                            AppTab.BUDGETS -> BudgetsScreen(repo, mod)
                            AppTab.ACCOUNTS -> AccountsScreen(repo, mod)
                            AppTab.CATEGORIES -> CategoriesScreen(repo, mod)
                        }
                    }
                }
            }
        }
    }
}
