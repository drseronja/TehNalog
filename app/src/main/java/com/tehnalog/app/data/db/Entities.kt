package com.tehnalog.app.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tehnalog.app.data.model.Billing
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority

@Entity(tableName = "clients", indices = [Index("name")])
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val phone: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "work_orders",
    foreignKeys = [
        ForeignKey(
            entity = Client::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("clientId"), Index("status")],
)
data class WorkOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val title: String,
    val description: String = "",
    val workDone: String = "",
    val type: OrderType = OrderType.FIELD_WORK,
    val category: Category = Category.OTHER,
    val priority: Priority = Priority.NORMAL,
    val status: OrderStatus = OrderStatus.NOT_STARTED,
    val materials: String = "",
    val billing: Billing = Billing.UNDEFINED,
    /** Da li je naplaćeno (Da/Ne). */
    val paid: Boolean = false,
    /** Naplaćeni iznos – samo kad je [paid] = true. */
    val paidAmount: Double? = null,
    val currency: Currency = Currency.BAM,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "order_photos",
    foreignKeys = [
        ForeignKey(
            entity = WorkOrder::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("orderId")],
)
data class OrderPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val fileName: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Nalog + osnovni podaci o klijentu za liste i detalje. */
data class OrderListItem(
    @Embedded val order: WorkOrder,
    val clientName: String,
    val clientAddress: String,
    val clientPhone: String,
    val photoCount: Int,
)

/** Klijent + broj naloga (ukupno / otvoreno). */
data class ClientWithStats(
    @Embedded val client: Client,
    val totalOrders: Int,
    val openOrders: Int,
)
