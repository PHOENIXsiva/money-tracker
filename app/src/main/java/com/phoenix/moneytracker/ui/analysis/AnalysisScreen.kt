package com.phoenix.moneytracker.ui.analysis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.moneytracker.data.local.entity.TransactionType
import com.phoenix.moneytracker.data.repository.MoneyRepository
import com.phoenix.moneytracker.ui.util.formatPaise
import com.phoenix.moneytracker.ui.util.formatYearMonth
import com.phoenix.moneytracker.ui.util.monthBounds
import java.time.YearMonth

private data class CategorySlice(
    val name: String,
    val amountPaise: Long,
    val color: Color,
    val percent: Float
)

@Composable
fun AnalysisScreen(
    repo: MoneyRepository,
    modifier: Modifier = Modifier
) {
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val (startMillis, endMillis) = remember(activeMonth) { monthBounds(activeMonth) }
    val records by repo.observeTransactions(startMillis, endMillis).collectAsState(initial = emptyList())

    val filtered = remember(records, selectedType) {
        records.filter { it.type == selectedType }
    }
    val totalPaise = remember(filtered) { filtered.sumOf { it.amountPaise } }

    val slices = remember(filtered, totalPaise) {
        if (totalPaise <= 0L) emptyList()
        else filtered
            .groupBy { it.categoryName ?: "Uncategorized" }
            .map { (name, list) ->
                val sum = list.sumOf { it.amountPaise }
                val hex = list.firstOrNull()?.categoryColor ?: 0xFF607D8B
                CategorySlice(
                    name = name,
                    amountPaise = sum,
                    color = Color(hex),
                    percent = (sum.toFloat() / totalPaise.toFloat())
                )
            }
            .sortedByDescending { it.amountPaise }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Month Switcher
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = { activeMonth = activeMonth.minusMonths(1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
            }
            Text(
                text = formatYearMonth(activeMonth),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { activeMonth = activeMonth.plusMonths(1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
            }
        }

        // Expense / Income Toggle
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = {
                        Text(
                            if (type == TransactionType.EXPENSE) "Expense Overview" else "Income Overview"
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (slices.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No ${selectedType.name.lowercase()} data for ${formatYearMonth(activeMonth)}.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Donut Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    var startAngle = -90f
                    slices.forEach { slice ->
                        val sweep = slice.percent * 360f
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = if (slices.size > 1) (sweep - 1.5f).coerceAtLeast(1f) else sweep,
                            useCenter = false,
                            style = Stroke(width = 34.dp.toPx(), cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (selectedType == TransactionType.EXPENSE) "Spent" else "Earned",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = formatPaise(totalPaise),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Category Breakdown List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(slices) { slice ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(slice.color)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(slice.name, fontWeight = FontWeight.Medium)
                                }
                                Text(
                                    text = "${formatPaise(slice.amountPaise)} (${"%.1f".format(slice.percent * 100)}%)",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { slice.percent.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = slice.color
                            )
                        }
                    }
                }
            }
        }
    }
}
