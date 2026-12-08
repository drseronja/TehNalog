package com.tehnalog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.ui.theme.accentColor
import com.tehnalog.app.ui.theme.badgeColor
import com.tehnalog.app.ui.theme.icon

/** Obojena značka statusa ("Nije počelo", "U toku", "Završeno"). */
@Composable
fun StatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    showDropdownArrow: Boolean = false,
) {
    Surface(
        color = status.badgeColor(),
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (large) 14.dp else 10.dp,
                vertical = if (large) 8.dp else 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(status.icon(), contentDescription = null, modifier = Modifier.size(if (large) 18.dp else 14.dp))
            Text(
                status.label,
                style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (showDropdownArrow) {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Značka statusa na koju se klikne -> meni za brzu promjenu statusa. */
@Composable
fun StatusSelector(
    status: OrderStatus,
    onChange: (OrderStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true }
                .padding(vertical = 6.dp, horizontal = 2.dp),
        ) {
            StatusBadge(status, showDropdownArrow = true)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            OrderStatus.entries.forEach { s ->
                DropdownMenuItem(
                    text = { StatusBadge(s, large = true) },
                    onClick = {
                        expanded = false
                        if (s != status) onChange(s)
                    },
                    trailingIcon = if (s == status) {
                        { Icon(Icons.Filled.Check, contentDescription = "Trenutni status") }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/** Tri velika dugmeta za status – lako za pritisnuti na terenu (i sa rukavicama). */
@Composable
fun StatusButtons(
    status: OrderStatus,
    onChange: (OrderStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OrderStatus.entries.forEach { s ->
            val btnModifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
            val padding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
            if (s == status) {
                Button(
                    onClick = { onChange(s) },
                    modifier = btnModifier,
                    contentPadding = padding,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = s.badgeColor(),
                        contentColor = Color.White,
                    ),
                ) { StatusButtonContent(s) }
            } else {
                OutlinedButton(
                    onClick = { onChange(s) },
                    modifier = btnModifier,
                    contentPadding = padding,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, s.accentColor()),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = s.accentColor()),
                ) { StatusButtonContent(s) }
            }
        }
    }
}

@Composable
private fun StatusButtonContent(s: OrderStatus) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(s.icon(), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            s.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val urgent = priority == Priority.URGENT
    val accent = priority.accentColor()
    Surface(
        shape = RoundedCornerShape(50),
        color = if (urgent) priority.badgeColor() else Color.Transparent,
        contentColor = if (urgent) Color.White else accent,
        border = if (urgent) null else BorderStroke(1.dp, accent),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (urgent) {
                Icon(Icons.Filled.PriorityHigh, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(priority.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}
