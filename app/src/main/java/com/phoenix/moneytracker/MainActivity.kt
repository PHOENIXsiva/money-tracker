package com.phoenix.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.ui.entry.AddEditRecordScreen
import com.phoenix.moneytracker.ui.records.RecordsScreen
import com.phoenix.moneytracker.ui.util.formatPaise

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
                        when (currentTab) {
                            AppTab.RECORDS -> RecordsScreen(
                                repo = repo,
                                modifier = Modifier.padding(innerPadding)
                            )
                            AppTab.ACCOUNTS -> {
                                val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
                                val totalBal = accounts.sumOf { it.currentBalancePaise }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            Column(Modifier.padding(16.dp)) {
                                                Text("All Accounts Balance", style = MaterialTheme.typography.labelMedium)
                                                Text(formatPaise(totalBal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    items(accounts) { acc ->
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
                                }
                            }
                            AppTab.CATEGORIES -> {
                                val categories by repo.observeCategories().collectAsState(initial = emptyList())
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(categories) { cat ->
                                        Card(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(cat.name, fontWeight = FontWeight.Medium)
                                                Text(cat.type.name, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                            AppTab.ANALYSIS, AppTab.BUDGETS -> {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${currentTab.label} — Coming in Step 7")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
