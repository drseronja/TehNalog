package com.tehnalog.app.ui.orders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.db.OrderListItem
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.util.matchesQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderFilter(
    val status: OrderStatus? = null,
    val type: OrderType? = null,
    val priority: Priority? = null,
    val category: Category? = null,
) {
    val extraCount: Int get() = listOfNotNull(type, priority, category).size
}

data class OrdersUiState(
    val items: List<OrderListItem> = emptyList(),
    /** Broj naloga po statusu (null = "Sve") nakon primjene pretrage i dodatnih filtera. */
    val counts: Map<OrderStatus?, Int> = emptyMap(),
    val filter: OrderFilter = OrderFilter(),
    val loading: Boolean = true,
)

@OptIn(FlowPreview::class)
class OrdersViewModel(private val repo: Repository) : ViewModel() {

    var query by mutableStateOf("")
        private set

    private val filter = MutableStateFlow(OrderFilter())

    val state: StateFlow<OrdersUiState> = combine(
        repo.observeOrders(),
        filter,
        snapshotFlow { query }.debounce(150),
    ) { all, f, q ->
        val base = all.filter { it.matches(f, q) }
        val counts = HashMap<OrderStatus?, Int>()
        counts[null] = base.size
        OrderStatus.entries.forEach { s -> counts[s] = base.count { it.order.status == s } }
        val items = if (f.status == null) base else base.filter { it.order.status == f.status }
        OrdersUiState(items = items, counts = counts, filter = f, loading = false)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState())

    fun updateQuery(value: String) {
        query = value
    }

    fun setStatusFilter(status: OrderStatus?) = filter.update { it.copy(status = status) }
    fun setTypeFilter(type: OrderType?) = filter.update { it.copy(type = type) }
    fun setPriorityFilter(priority: Priority?) = filter.update { it.copy(priority = priority) }
    fun setCategoryFilter(category: Category?) = filter.update { it.copy(category = category) }
    fun clearExtraFilters() = filter.update { it.copy(type = null, priority = null, category = null) }

    fun changeStatus(orderId: Long, status: OrderStatus) {
        viewModelScope.launch { repo.setStatus(orderId, status) }
    }

    private fun OrderListItem.matches(f: OrderFilter, q: String): Boolean {
        if (f.type != null && order.type != f.type) return false
        if (f.priority != null && order.priority != f.priority) return false
        if (f.category != null && order.category != f.category) return false
        if (q.isBlank()) return true
        val haystack = buildString {
            append(clientName).append(' ')
            append(clientAddress).append(' ')
            append(clientPhone).append(' ')
            append(order.title).append(' ')
            append(order.description).append(' ')
            append(order.workDone).append(' ')
            append(order.materials).append(' ')
            append('#').append(order.id)
        }
        return matchesQuery(haystack, q)
    }
}
