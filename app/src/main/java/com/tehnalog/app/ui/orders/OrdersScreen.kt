@file:OptIn(ExperimentalMaterial3Api::class)

package com.tehnalog.app.ui.orders

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.ui.components.ChoiceChips
import com.tehnalog.app.ui.components.EmptyState
import com.tehnalog.app.ui.components.FieldLabel
import com.tehnalog.app.ui.components.OrderCard
import com.tehnalog.app.ui.components.SearchField
import com.tehnalog.app.ui.components.SectionCard
import com.tehnalog.app.ui.theme.badgeColor

@Composable
fun OrdersScreen(
    vm: OrdersViewModel,
    bottomBar: @Composable () -> Unit,
    onOpenOrder: (Long) -> Unit,
    onNewOrder: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nalozi", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showFilters = !showFilters }) {
                        BadgedBox(badge = {
                            if (state.filter.extraCount > 0) Badge { Text("${state.filter.extraCount}") }
                        }) {
                            Icon(Icons.Filled.FilterList, contentDescription = "Filteri")
                        }
                    }
                },
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewOrder,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Novi nalog") },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(
                    value = vm.query,
                    onValueChange = vm::updateQuery,
                    placeholder = "Klijent, adresa, opis, materijal…",
                )
                StatusFilterRow(
                    selected = state.filter.status,
                    counts = state.counts,
                    onSelect = vm::setStatusFilter,
                )
                if (showFilters) {
                    SectionCard(title = null) {
                        FieldLabel("Tip naloga")
                        ChoiceChips(
                            options = listOf<OrderType?>(null) + OrderType.entries,
                            selected = state.filter.type,
                            label = { it?.label ?: "Svi" },
                            onSelect = vm::setTypeFilter,
                        )
                        FieldLabel("Prioritet")
                        ChoiceChips(
                            options = listOf<Priority?>(null) + Priority.entries,
                            selected = state.filter.priority,
                            label = { it?.label ?: "Svi" },
                            onSelect = vm::setPriorityFilter,
                        )
                        FieldLabel("Kategorija")
                        ChoiceChips(
                            options = listOf<Category?>(null) + Category.entries,
                            selected = state.filter.category,
                            label = { it?.label ?: "Sve" },
                            onSelect = vm::setCategoryFilter,
                        )
                        if (state.filter.extraCount > 0) {
                            TextButton(onClick = vm::clearExtraFilters) { Text("Poništi filtere") }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!state.loading && state.items.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            title = if ((state.counts[null] ?: 0) == 0 && vm.query.isBlank()) "Nema naloga" else "Nema rezultata",
                            subtitle = "Dodajte novi nalog dugmetom \"Novi nalog\" ili promijenite filtere.",
                        )
                    }
                }
                items(state.items, key = { it.order.id }) { item ->
                    OrderCard(
                        item = item,
                        onClick = { onOpenOrder(item.order.id) },
                        onStatusChange = { s -> vm.changeStatus(item.order.id, s) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusFilterRow(
    selected: OrderStatus?,
    counts: Map<OrderStatus?, Int>,
    onSelect: (OrderStatus?) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val options = listOf<OrderStatus?>(null) + OrderStatus.entries
        options.forEach { s ->
            val isSel = s == selected
            val label = (s?.label ?: "Sve") + " (${counts[s] ?: 0})"
            FilterChip(
                selected = isSel,
                onClick = { onSelect(s) },
                label = { Text(label, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = s?.badgeColor() ?: MaterialTheme.colorScheme.primary,
                    selectedLabelColor = if (s == null) MaterialTheme.colorScheme.onPrimary else Color.White,
                ),
                modifier = Modifier.heightIn(min = 40.dp),
            )
        }
    }
}
