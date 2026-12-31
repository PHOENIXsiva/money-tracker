package com.phoenix.moneytracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CalculatorKeypad(
    onKey: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("C", "÷", "×", "⌫"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("00", "0", ".", "✓")
    )

    Column(
        modifier = modifier.fillMaxWidth().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { label ->
                    val isPrimary = label == "✓"
                    val isOperator = label in listOf("C", "÷", "×", "⌫", "-", "+", "=")
                    val colors = when {
                        isPrimary -> ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        isOperator -> ButtonDefaults.filledTonalButtonColors()
                        else -> ButtonDefaults.outlinedButtonColors()
                    }

                    Button(
                        onClick = {
                            when (label) {
                                "C" -> onClear()
                                "⌫" -> onBackspace()
                                "=" -> onEvaluate()
                                "✓" -> onSave()
                                else -> onKey(label)
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = colors,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 18.sp,
                            fontWeight = if (isPrimary || isOperator) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
