package com.phoenix.moneytracker.ui.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.CategoryEntity
import com.phoenix.moneytracker.data.local.entity.CategoryType
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.AppIcons
import com.phoenix.moneytracker.ui.util.IconAndColorPicker
import com.phoenix.moneytracker.ui.util.IconBadge
import kotlinx.coroutines.launch

@Composable
fun CategoriesScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val categories by repo.observeCategories().collectAsState(initial = emptyList())
    val expenseCats = categories.filter { it.type == CategoryType.EXPENSE }
    val incomeCats = categories.filter { it.type == CategoryType.INCOME }

    var showDialog by remember { mutableStateOf(false) }
    var editingCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(CategoryType.EXPENSE) }
    var iconKey by remember { mutableStateOf("tag") }
    var colorHex by remember { mutableStateOf(0xFFE65100L) }

    fun openCreate() {
        editingCat = null
        nameInput = ""
        selectedType = CategoryType.EXPENSE
        iconKey = "tag"
        colorHex = AppIcons.colorPalette[categories.size % AppIcons.colorPalette.size]
        showDialog = true
    }

    fun openEdit(cat: CategoryEntity) {
        editingCat = cat
        nameInput = cat.name
        selectedType = cat.type
        iconKey = cat.iconKey
        colorHex = cat.colorHex
        showDialog = true
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            OutlinedButton(
                onClick = { openCreate() },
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
        items(expenseCats, key = { it.id }) { cat -> CategoryRow(cat, onClick = { openEdit(cat) }) }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Income Categories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(incomeCats, key = { it.id }) { cat -> CategoryRow(cat, onClick = { openEdit(cat) }) }
    }

    if (showDialog) {
        val currentEdit = editingCat
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (currentEdit == null) "New Category" else "Edit Category") },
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
                    Text("Icon & Color", style = MaterialTheme.typography.labelMedium)
                    IconAndColorPicker(
                        icons = AppIcons.categoryIcons,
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
                        scope.launch {
                            repo.saveCategory(
                                CategoryEntity(
                                    id = currentEdit?.id ?: 0L,
                                    name = trimmed,
                                    type = selectedType,
                                    iconKey = iconKey,
                                    colorHex = colorHex
                                )
                            )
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

@Composable
private fun CategoryRow(cat: CategoryEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(iconKey = cat.iconKey, colorHex = cat.colorHex, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(cat.name, fontWeight = FontWeight.Medium)
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit Category",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
