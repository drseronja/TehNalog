package com.tehnalog.app.ui.orders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.db.Client
import com.tehnalog.app.data.db.WorkOrder
import com.tehnalog.app.data.model.Billing
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.util.Dates
import com.tehnalog.app.util.Money
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OrderForm(
    val clientId: Long? = null,
    val clientName: String = "",
    val clientAddress: String = "",
    val title: String = "",
    val description: String = "",
    val workDone: String = "",
    val type: OrderType = OrderType.FIELD_WORK,
    val category: Category = Category.CCTV,
    val priority: Priority = Priority.NORMAL,
    val status: OrderStatus = OrderStatus.NOT_STARTED,
    val materials: String = "",
    val billing: Billing = Billing.UNDEFINED,
    val paid: Boolean = false,
    val paidAmountText: String = "",
    val currency: Currency = Currency.BAM,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

enum class DateField { CREATED, COMPLETED }

class OrderEditViewModel(
    private val repo: Repository,
    val orderId: Long?,
    presetClientId: Long?,
) : ViewModel() {

    val isNew: Boolean = orderId == null

    var form by mutableStateOf(OrderForm())
        private set
    var loaded by mutableStateOf(orderId == null)
        private set
    var dirty by mutableStateOf(false)
        private set
    var showErrors by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set

    val clients: StateFlow<List<Client>> = repo.observeClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (orderId != null) {
                val o = repo.getOrder(orderId)
                if (o != null) {
                    val c = repo.getClient(o.clientId)
                    form = OrderForm(
                        clientId = o.clientId,
                        clientName = c?.name.orEmpty(),
                        clientAddress = c?.address.orEmpty(),
                        title = o.title,
                        description = o.description,
                        workDone = o.workDone,
                        type = o.type,
                        category = o.category,
                        priority = o.priority,
                        status = o.status,
                        materials = o.materials,
                        billing = o.billing,
                        paid = o.paid,
                        paidAmountText = o.paidAmount?.let { Money.toInput(it) }.orEmpty(),
                        currency = o.currency,
                        createdAt = o.createdAt,
                        completedAt = o.completedAt,
                    )
                }
                loaded = true
            } else if (presetClientId != null) {
                repo.getClient(presetClientId)?.let { c ->
                    form = form.copy(clientId = c.id, clientName = c.name, clientAddress = c.address)
                }
            }
        }
    }

    fun update(transform: (OrderForm) -> OrderForm) {
        form = transform(form)
        dirty = true
    }

    fun setStatus(status: OrderStatus) = update {
        val completed = if (status == OrderStatus.DONE) (it.completedAt ?: System.currentTimeMillis()) else null
        it.copy(status = status, completedAt = completed)
    }

    fun selectClient(client: Client) = update {
        it.copy(clientId = client.id, clientName = client.name, clientAddress = client.address)
    }

    fun setDate(field: DateField, pickerUtcMillis: Long) = update {
        when (field) {
            DateField.CREATED -> it.copy(createdAt = Dates.mergePickedDate(pickerUtcMillis, it.createdAt))
            DateField.COMPLETED -> it.copy(
                completedAt = Dates.mergePickedDate(pickerUtcMillis, it.completedAt ?: System.currentTimeMillis()),
            )
        }
    }

    /** Greška u iznosu: izabrano "Da" a iznos prazan ili neispravan. */
    val amountError: Boolean
        get() = showErrors && form.paid && Money.parse(form.paidAmountText) == null

    fun clearCompletedDate() = update { it.copy(completedAt = null) }

    fun quickAddClient(name: String, address: String, phone: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val id = repo.saveClient(Client(name = name, address = address, phone = phone))
            update { it.copy(clientId = id, clientName = name, clientAddress = address) }
            onDone()
        }
    }

    /** [onSaved] dobija id naloga i informaciju da li je nalog nov. */
    fun save(onSaved: (Long, Boolean) -> Unit) {
        val f = form
        val clientId = f.clientId
        val amount = if (f.paid) Money.parse(f.paidAmountText) else null
        if (clientId == null || f.title.isBlank() || (f.paid && amount == null)) {
            showErrors = true
            return
        }
        if (saving) return
        saving = true
        viewModelScope.launch {
            val existing = orderId?.let { repo.getOrder(it) }
            val order = WorkOrder(
                id = orderId ?: 0L,
                clientId = clientId,
                title = f.title.trim(),
                description = f.description.trim(),
                workDone = f.workDone.trim(),
                type = f.type,
                category = f.category,
                priority = f.priority,
                status = f.status,
                materials = f.materials.trim(),
                billing = f.billing,
                paid = f.paid,
                paidAmount = amount,
                currency = f.currency,
                createdAt = f.createdAt,
                completedAt = f.completedAt,
                updatedAt = existing?.updatedAt ?: System.currentTimeMillis(),
            )
            val id = repo.saveOrder(order)
            saving = false
            dirty = false
            onSaved(id, isNew)
        }
    }
}
