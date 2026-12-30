package com.phoenix.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as MoneyTrackerApp).repository
        setContent {
            MaterialTheme {
                val accounts by repo.observeAccountsWithBalances().collectAsState(initial = emptyList())
                val categories by repo.observeCategories().collectAsState(initial = emptyList())
                Surface(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("MoneyTracker — Room DB Ready", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            Text("Accounts (${accounts.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(accounts) { acc ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(acc.name)
                                    Text("₹%.2f".format(acc.currentBalancePaise / 100.0))
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("Categories (${categories.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(categories) { cat ->
                            Text("• ${cat.name} (${cat.type})", modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
}
