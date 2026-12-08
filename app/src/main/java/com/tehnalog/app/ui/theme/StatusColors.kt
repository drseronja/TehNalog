package com.tehnalog.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.Priority

/** Puna boja značke (bijeli tekst) – ista u svijetloj i tamnoj temi. */
fun OrderStatus.badgeColor(): Color = when (this) {
    OrderStatus.NOT_STARTED -> Color(0xFF64748B)
    OrderStatus.IN_PROGRESS -> Color(0xFFC2410C)
    OrderStatus.DONE -> Color(0xFF15803D)
}

/** Boja za tekst/obrub – svjetlija u tamnoj temi radi čitljivosti. */
@Composable
fun OrderStatus.accentColor(): Color {
    val dark = LocalDarkTheme.current
    return when (this) {
        OrderStatus.NOT_STARTED -> if (dark) Color(0xFF94A3B8) else Color(0xFF64748B)
        OrderStatus.IN_PROGRESS -> if (dark) Color(0xFFFB923C) else Color(0xFFC2410C)
        OrderStatus.DONE -> if (dark) Color(0xFF4ADE80) else Color(0xFF15803D)
    }
}

fun OrderStatus.icon(): ImageVector = when (this) {
    OrderStatus.NOT_STARTED -> Icons.Filled.HourglassEmpty
    OrderStatus.IN_PROGRESS -> Icons.Filled.Autorenew
    OrderStatus.DONE -> Icons.Filled.CheckCircle
}

fun Priority.badgeColor(): Color = when (this) {
    Priority.URGENT -> Color(0xFFB91C1C)
    Priority.NORMAL -> Color(0xFF1F5FA8)
    Priority.LOW -> Color(0xFF64748B)
}

@Composable
fun Priority.accentColor(): Color {
    val dark = LocalDarkTheme.current
    return when (this) {
        Priority.URGENT -> if (dark) Color(0xFFF87171) else Color(0xFFB91C1C)
        Priority.NORMAL -> MaterialTheme.colorScheme.primary
        Priority.LOW -> if (dark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }
}
