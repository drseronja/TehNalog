package com.tehnalog.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import kotlinx.coroutines.flow.Flow

private const val ORDER_SELECT =
    "SELECT o.*, c.name AS clientName, c.address AS clientAddress, c.phone AS clientPhone, " +
        "(SELECT COUNT(*) FROM order_photos p WHERE p.orderId = o.id) AS photoCount " +
        "FROM work_orders o INNER JOIN clients c ON c.id = o.clientId"

// Otvoreni nalozi prvi, zatim hitni, pa najnoviji.
private const val ORDER_SORT =
    " ORDER BY CASE o.status WHEN 'DONE' THEN 1 ELSE 0 END, " +
        "CASE o.priority WHEN 'URGENT' THEN 0 WHEN 'NORMAL' THEN 1 ELSE 2 END, " +
        "o.createdAt DESC"

@Dao
interface ClientDao {
    @Query(
        "SELECT c.*, " +
            "(SELECT COUNT(*) FROM work_orders o WHERE o.clientId = c.id) AS totalOrders, " +
            "(SELECT COUNT(*) FROM work_orders o WHERE o.clientId = c.id AND o.status != 'DONE') AS openOrders " +
            "FROM clients c ORDER BY c.name COLLATE NOCASE"
    )
    fun observeAllWithStats(): Flow<List<ClientWithStats>>

    @Query("SELECT * FROM clients ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Client>>

    @Query("SELECT * FROM clients WHERE id = :id")
    fun observe(id: Long): Flow<Client?>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun get(id: Long): Client?

    @Query("SELECT * FROM clients")
    suspend fun getAll(): List<Client>

    @Query("SELECT COUNT(*) FROM clients")
    suspend fun count(): Int

    @Insert
    suspend fun insert(client: Client): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clients: List<Client>)

    @Update
    suspend fun update(client: Client)

    @Delete
    suspend fun delete(client: Client)

    @Query("DELETE FROM clients")
    suspend fun deleteAll()
}

@Dao
interface OrderDao {
    @Query(ORDER_SELECT + ORDER_SORT)
    fun observeList(): Flow<List<OrderListItem>>

    @Query(ORDER_SELECT + " WHERE o.clientId = :clientId" + ORDER_SORT)
    fun observeListForClient(clientId: Long): Flow<List<OrderListItem>>

    @Query(ORDER_SELECT + " WHERE o.id = :id")
    fun observeItem(id: Long): Flow<OrderListItem?>

    @Query("SELECT * FROM work_orders WHERE id = :id")
    suspend fun get(id: Long): WorkOrder?

    @Query("SELECT * FROM work_orders")
    suspend fun getAll(): List<WorkOrder>

    @Query("SELECT COUNT(*) FROM work_orders")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM work_orders WHERE status != 'DONE'")
    suspend fun countOpen(): Int

    @Query("SELECT COALESCE(SUM(paidAmount), 0) FROM work_orders WHERE paid = 1 AND currency = :currency")
    suspend fun sumPaid(currency: Currency): Double

    @Insert
    suspend fun insert(order: WorkOrder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<WorkOrder>)

    @Update
    suspend fun update(order: WorkOrder)

    @Query("UPDATE work_orders SET status = :status, completedAt = :completedAt, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: Long, status: OrderStatus, completedAt: Long?, now: Long)

    @Query("UPDATE work_orders SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("DELETE FROM work_orders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM work_orders")
    suspend fun deleteAll()
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM order_photos WHERE orderId = :orderId ORDER BY createdAt, id")
    fun observeForOrder(orderId: Long): Flow<List<OrderPhoto>>

    @Query("SELECT * FROM order_photos WHERE orderId = :orderId ORDER BY createdAt, id")
    suspend fun getForOrder(orderId: Long): List<OrderPhoto>

    @Query(
        "SELECT p.fileName FROM order_photos p " +
            "INNER JOIN work_orders o ON o.id = p.orderId WHERE o.clientId = :clientId"
    )
    suspend fun fileNamesForClient(clientId: Long): List<String>

    @Query("SELECT * FROM order_photos")
    suspend fun getAll(): List<OrderPhoto>

    @Query("SELECT COUNT(*) FROM order_photos")
    suspend fun count(): Int

    @Insert
    suspend fun insert(photo: OrderPhoto): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<OrderPhoto>)

    @Delete
    suspend fun delete(photo: OrderPhoto)

    @Query("DELETE FROM order_photos")
    suspend fun deleteAll()
}
