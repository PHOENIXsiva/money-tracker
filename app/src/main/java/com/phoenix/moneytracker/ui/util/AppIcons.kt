package com.phoenix.moneytracker.ui.util

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class IconOption(val key: String, val label: String, val vector: ImageVector)

object AppIcons {
    val accountIcons = listOf(
        IconOption("wallet", "Wallet", Icons.Default.AccountBalanceWallet),
        IconOption("bank", "Bank", Icons.Default.AccountBalance),
        IconOption("card", "Card", Icons.Default.CreditCard),
        IconOption("upi", "UPI / QR", Icons.Default.QrCode2),
        IconOption("cash", "Cash", Icons.Default.Payments),
        IconOption("savings", "Savings", Icons.Default.Savings)
    )

    val categoryIcons = listOf(
        IconOption("food", "Food", Icons.Default.Restaurant),
        IconOption("cart", "Groceries", Icons.Default.ShoppingCart),
        IconOption("bus", "Transport", Icons.Default.DirectionsBus),
        IconOption("fuel", "Fuel", Icons.Default.LocalGasStation),
        IconOption("bolt", "Bills", Icons.Default.Bolt),
        IconOption("home", "Rent / Home", Icons.Default.Home),
        IconOption("bag", "Shopping", Icons.Default.ShoppingBag),
        IconOption("health", "Health", Icons.Default.LocalHospital),
        IconOption("movie", "Fun", Icons.Default.Movie),
        IconOption("school", "Education", Icons.Default.School),
        IconOption("gift", "Gift", Icons.Default.CardGiftcard),
        IconOption("phone", "Recharge", Icons.Default.PhoneAndroid),
        IconOption("salary", "Salary", Icons.Default.Work),
        IconOption("invest", "Invest", Icons.Default.TrendingUp),
        IconOption("other", "Other", Icons.Default.MoreHoriz),
        IconOption("tag", "Tag", Icons.Default.Label)
    )

    val colorPalette = listOf(
        0xFF2E7D32L, 0xFF1565C0L, 0xFFE65100L, 0xFFC62828L,
        0xFF6A1B9AL, 0xFFAD1457L, 0xFF00695CL, 0xFF0277BDL,
        0xFFEF6C00L, 0xFF455A64L
    )

    private val allMap: Map<String, ImageVector> =
        (accountIcons + categoryIcons).associate { it.key to it.vector }

    fun resolve(key: String?): ImageVector = allMap[key] ?: Icons.Default.Label
}

@Composable
fun IconBadge(
    iconKey: String?,
    colorHex: Long,
    size: Dp = 40.dp,
    overrideVector: ImageVector? = null
) {
    val bg = Color(colorHex)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = overrideVector ?: AppIcons.resolve(iconKey),
            contentDescription = null,
            tint = bg,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun IconAndColorPicker(
    icons: List<IconOption>,
    selectedIconKey: String,
    selectedColorHex: Long,
    onIconSelect: (String) -> Unit,
    onColorSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(icons) { item ->
                val isSelected = item.key == selectedIconKey
                val accent = Color(selectedColorHex)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = if (isSelected) accent else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onIconSelect(item.key) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.vector,
                        contentDescription = item.label,
                        tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppIcons.colorPalette) { hex ->
                val isSelected = hex == selectedColorHex
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 2.5.dp else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onColorSelect(hex) }
                )
            }
        }
    }
}
