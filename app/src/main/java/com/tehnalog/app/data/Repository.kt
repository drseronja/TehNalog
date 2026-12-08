package com.tehnalog.app.data

import android.net.Uri
import com.tehnalog.app.data.db.AppDatabase
import com.tehnalog.app.data.db.Client
import com.tehnalog.app.data.db.ClientWithStats
import com.tehnalog.app.data.db.OrderListItem
import com.tehnalog.app.data.db.OrderPhoto
import com.tehnalog.app.data.db.WorkOrder
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import kotlinx.coroutines.flow.Flow

data class DbStats(
    val clients: Int,
    val orders: Int,
    val openOrders: Int,
    val photos: Int,
    val paidBam: Double,
    val paidEur: Double,
)

class Repository(db: AppDatabase, val photos: PhotoStore) {
    private val clientDao = db.clientDao()
    private val orderDao = db.orderDao()
    private val photoDao = db.photoDao()

    // ---------- Klijenti ----------
    fun observeClients(): Flow<List<Client>> = clientDao.observeAll()
    fun observeClientsWithStats(): Flow<List<ClientWithStats>> = clientDao.observeAllWithStats()
    fun observeClient(id: Long): Flow<Client?> = clientDao.observe(id)
    suspend fun getClient(id: Long): Client? = clientDao.get(id)

    suspend fun saveClient(client: Client): Long =
        if (client.id == 0L) {
            clientDao.insert(client)
        } else {
            clientDao.update(client)
            client.id
        }

    /** Briše klijenta, sve njegove naloge (CASCADE) i fajlove fotografija. */
    suspend fun deleteClient(client: Client) {
        photoDao.fileNamesForClient(client.id).forEach { photos.delete(it) }
        clientDao.delete(client)
    }

    // ---------- Nalozi ----------
    fun observeOrders(): Flow<List<OrderListItem>> = orderDao.observeList()
    fun observeOrdersForClient(clientId: Long): Flow<List<OrderListItem>> = orderDao.observeListForClient(clientId)
    fun observeOrderItem(id: Long): Flow<OrderListItem?> = orderDao.observeItem(id)
    suspend fun getOrder(id: Long): WorkOrder? = orderDao.get(id)

    suspend fun saveOrder(order: WorkOrder): Long {
        val now = System.currentTimeMillis()
        return if (order.id == 0L) {
            orderDao.insert(order.copy(updatedAt = now))
        } else {
            orderDao.update(order.copy(updatedAt = now))
            order.id
        }
    }

    /** Brza promjena statusa. "Završeno" automatski upisuje datum završetka. */
    suspend fun setStatus(orderId: Long, status: OrderStatus) {
        val order = orderDao.get(orderId) ?: return
        if (order.status == status) return
        val now = System.currentTimeMillis()
        val completedAt = if (status == OrderStatus.DONE) (order.completedAt ?: now) else null
        orderDao.updateStatus(orderId, status, completedAt, now)
    }

    suspend fun deleteOrder(orderId: Long) {
        photoDao.getForOrder(orderId).forEach { photos.delete(it.fileName) }
        orderDao.deleteById(orderId)
    }

    // ---------- Fotografije ----------
    fun observePhotos(orderId: Long): Flow<List<OrderPhoto>> = photoDao.observeForOrder(orderId)

    /** Vraća broj uspješno dodatih fotografija. */
    suspend fun addPhotosFromUris(orderId: Long, uris: List<Uri>): Int {
        var added = 0
        for (uri in uris) {
            val name = photos.importFromUri(uri) ?: continue
            photoDao.insert(OrderPhoto(orderId = orderId, fileName = name))
            added++
        }
        if (added > 0) orderDao.touch(orderId, System.currentTimeMillis())
        return added
    }

    suspend fun deletePhoto(photo: OrderPhoto) {
        photoDao.delete(photo)
        photos.delete(photo.fileName)
    }

    suspend fun stats(): DbStats = DbStats(
        clients = clientDao.count(),
        orders = orderDao.count(),
        openOrders = orderDao.countOpen(),
        photos = photoDao.count(),
        paidBam = orderDao.sumPaid(Currency.BAM),
        paidEur = orderDao.sumPaid(Currency.EUR),
    )
}
