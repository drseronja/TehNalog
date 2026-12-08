package com.tehnalog.app.ui.clients

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.db.Client
import com.tehnalog.app.data.db.ClientWithStats
import com.tehnalog.app.data.db.OrderListItem
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.util.matchesQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ---------------- Lista klijenata ----------------

class ClientsViewModel(repo: Repository) : ViewModel() {
    var query by mutableStateOf("")
        private set

    /** null = još se učitava */
    val clients: StateFlow<List<ClientWithStats>?> = combine(
        repo.observeClientsWithStats(),
        snapshotFlow { query },
    ) { list, q ->
        if (q.isBlank()) list
        else list.filter { matchesQuery("${it.client.name} ${it.client.address} ${it.client.phone} ${it.client.note}", q) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateQuery(value: String) {
        query = value
    }
}

// ---------------- Detalji klijenta + istorija ----------------

data class ClientDetailState(
    val client: Client? = null,
    val orders: List<OrderListItem> = emptyList(),
    val allCount: Int = 0,
    val openCount: Int = 0,
    val statusFilter: OrderStatus? = null,
    val loaded: Boolean = false,
)

class ClientDetailViewModel(private val repo: Repository, val clientId: Long) : ViewModel() {
    private val statusFilter = MutableStateFlow<OrderStatus?>(null)

    val state: StateFlow<ClientDetailState> = combine(
        repo.observeClient(clientId),
        repo.observeOrdersForClient(clientId),
        statusFilter,
    ) { client, orders, f ->
        ClientDetailState(
            client = client,
            orders = if (f == null) orders else orders.filter { it.order.status == f },
            allCount = orders.size,
            openCount = orders.count { it.order.status != OrderStatus.DONE },
            statusFilter = f,
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientDetailState())

    fun setStatusFilter(s: OrderStatus?) {
        statusFilter.value = s
    }

    fun changeStatus(orderId: Long, status: OrderStatus) {
        viewModelScope.launch { repo.setStatus(orderId, status) }
    }

    fun delete(onDone: () -> Unit) {
        val c = state.value.client ?: return
        viewModelScope.launch {
            repo.deleteClient(c)
            onDone()
        }
    }
}

// ---------------- Dodavanje / izmjena klijenta ----------------

class ClientEditViewModel(private val repo: Repository, val clientId: Long?) : ViewModel() {
    val isNew = clientId == null

    var name by mutableStateOf("")
    var address by mutableStateOf("")
    var phone by mutableStateOf("")
    var note by mutableStateOf("")
    var loaded by mutableStateOf(clientId == null)
        private set
    var showErrors by mutableStateOf(false)
        private set
    var dirty by mutableStateOf(false)
        private set

    private var original: Client? = null

    init {
        if (clientId != null) {
            viewModelScope.launch {
                repo.getClient(clientId)?.let { c ->
                    original = c
                    name = c.name
                    address = c.address
                    phone = c.phone
                    note = c.note
                }
                loaded = true
            }
        }
    }

    fun markDirty() {
        dirty = true
    }

    fun save(onSaved: (Long, Boolean) -> Unit) {
        if (name.isBlank()) {
            showErrors = true
            return
        }
        viewModelScope.launch {
            val base = original
            val client = base?.copy(
                name = name.trim(),
                address = address.trim(),
                phone = phone.trim(),
                note = note.trim(),
            ) ?: Client(name = name.trim(), address = address.trim(), phone = phone.trim(), note = note.trim())
            val id = repo.saveClient(client)
            dirty = false
            onSaved(id, isNew)
        }
    }
}
