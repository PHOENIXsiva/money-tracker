package com.phoenix.moneytracker.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.CategoryEntity
import com.phoenix.moneytracker.data.local.entity.CategoryType
import com.phoenix.moneytracker.data.repository.MoneyRepository
import kotlinx.coroutines.launch

private val palette = listOf(
    0xFFE65100L, 0xFF2E7D32L, 0xFF0277BDL, 0xFFC62828L,
    0xFFAD1457L, 0xFF6A1B9AL, 0xFF00695CL, 0xFF455A64L
)

@Composable
fun CategoriesScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val categories by repo.observeCategories().collectAsState(initial = emptyList())
    val expenseCats = categories.filter { it.type == CategoryType.EXPENSE }
    val incomeCats = categories.filter { it.type == CategoryType.INCOME }

    var showAddDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(CategoryType.EXPENSE) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add New Category")
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Expense Categories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(expenseCats, key = { it.id }) { cat -> CategoryRow(cat) }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Income Categories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(incomeCats, key = { it.id }) { cat -> CategoryRow(cat) }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Category Name (e.g., Fuel, Rent)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        val color = palette[categories.size % palette.size]
                        scope.launch {
                            repo.saveCategory(
                                CategoryEntity(
                                    name = trimmed,
                                    type = selectedType,
                                    iconKey = "tag",
                                    colorHex = color
                                )
                            )
                            nameInput = ""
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

@Composable
private fun CategoryRow(cat: CategoryEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(cat.colorHex))
            )
            Spacer(Modifier.width(12.dp))
            Text(cat.name, fontWeight = FontWeight.Medium)
        }
    }
}
