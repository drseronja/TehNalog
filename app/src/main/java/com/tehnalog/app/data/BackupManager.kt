package com.tehnalog.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.room.withTransaction
import com.tehnalog.app.data.db.AppDatabase
import com.tehnalog.app.data.db.Client
import com.tehnalog.app.data.db.OrderPhoto
import com.tehnalog.app.data.db.WorkOrder
import com.tehnalog.app.data.model.Billing
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.data.model.enumOrDefault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Izvoz / uvoz kompletne baze u jedan JSON fajl.
 * Fotografije se (opciono) ugrađuju kao Base64. Čitanje i pisanje je "streaming",
 * tako da ni veliki backup sa stotinama slika ne puni memoriju.
 *
 * Format:
 * {
 *   "format": "tehnalog-backup", "version": 1, "exportedAt": 1733650000000,
 *   "clients": [ {id, name, address, phone, note, createdAt} ],
 *   "orders":  [ {id, clientId, title, description, workDone, type, category, priority,
 *                 status, materials, billing, paid, paidAmount, currency, createdAt, completedAt, updatedAt} ],
 *   "photos":  [ {id, orderId, fileName, createdAt, data?} ]
 * }
 */
class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val photoStore: PhotoStore,
) {
    data class ExportResult(val clients: Int, val orders: Int, val photos: Int)
    data class ImportResult(val clients: Int, val orders: Int, val photos: Int, val skipped: Int)

    suspend fun exportBackup(uri: Uri, includePhotos: Boolean): ExportResult = withContext(Dispatchers.IO) {
        val clients = db.clientDao().getAll()
        val orders = db.orderDao().getAll()
        val photos = db.photoDao().getAll()
        var photosWithData = 0

        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Ne mogu otvoriti fajl za upis.")

        JsonWriter(OutputStreamWriter(BufferedOutputStream(out), Charsets.UTF_8)).use { w ->
            w.beginObject()
            w.name("format").value(FORMAT)
            w.name("version").value(VERSION.toLong())
            w.name("exportedAt").value(System.currentTimeMillis())

            w.name("clients").beginArray()
            for (c in clients) {
                w.beginObject()
                w.name("id").value(c.id)
                w.name("name").value(c.name)
                w.name("address").value(c.address)
                w.name("phone").value(c.phone)
                w.name("note").value(c.note)
                w.name("createdAt").value(c.createdAt)
                w.endObject()
            }
            w.endArray()

            w.name("orders").beginArray()
            for (o in orders) {
                w.beginObject()
                w.name("id").value(o.id)
                w.name("clientId").value(o.clientId)
                w.name("title").value(o.title)
                w.name("description").value(o.description)
                w.name("workDone").value(o.workDone)
                w.name("type").value(o.type.name)
                w.name("category").value(o.category.name)
                w.name("priority").value(o.priority.name)
                w.name("status").value(o.status.name)
                w.name("materials").value(o.materials)
                w.name("billing").value(o.billing.name)
                w.name("paid").value(o.paid)
                val amount = o.paidAmount
                if (amount != null) w.name("paidAmount").value(amount) else w.name("paidAmount").nullValue()
                w.name("currency").value(o.currency.name)
                w.name("createdAt").value(o.createdAt)
                val completed = o.completedAt
                if (completed != null) w.name("completedAt").value(completed)
                else w.name("completedAt").nullValue()
                w.name("updatedAt").value(o.updatedAt)
                w.endObject()
            }
            w.endArray()

            w.name("photos").beginArray()
            for (p in photos) {
                val f = photoStore.file(p.fileName)
                if (includePhotos && !f.exists()) continue
                w.beginObject()
                w.name("id").value(p.id)
                w.name("orderId").value(p.orderId)
                w.name("fileName").value(p.fileName)
                w.name("createdAt").value(p.createdAt)
                if (includePhotos) {
                    w.name("data").value(Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
                    photosWithData++
                }
                w.endObject()
            }
            w.endArray()

            w.endObject()
            w.flush()
        }
        ExportResult(clients.size, orders.size, photosWithData)
    }

    /** Uvoz ZAMJENJUJE sve postojeće podatke sadržajem backupa. */
    suspend fun importBackup(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "import_staging").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val clients = ArrayList<Client>()
            val orders = ArrayList<WorkOrder>()
            val photos = ArrayList<OrderPhoto>()
            var format: String? = null

            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Ne mogu otvoriti fajl.")

            try {
                JsonReader(InputStreamReader(BufferedInputStream(input), Charsets.UTF_8)).use { r ->
                    r.beginObject()
                    while (r.hasNext()) {
                        when (r.nextName()) {
                            "format" -> format = r.nextStringOrNull()
                            "clients" -> r.readArray { clients += readClient(r) }
                            "orders" -> r.readArray { orders += readOrder(r) }
                            "photos" -> r.readArray { readPhoto(r, staging)?.let { photos += it } }
                            else -> r.skipValue()
                        }
                    }
                    r.endObject()
                }
            } catch (e: IOException) {
                throw e
            } catch (e: Exception) {
                throw IOException("Fajl je oštećen ili nije ispravan JSON.", e)
            }

            if (format != FORMAT) throw IOException("Izabrani fajl nije TehNalog backup.")

            val clientIds = clients.map { it.id }.toHashSet()
            val validOrders = orders.filter { it.clientId in clientIds }
            val orderIds = validOrders.map { it.id }.toHashSet()
            val validPhotos = photos.filter { p ->
                p.orderId in orderIds &&
                    (File(staging, p.fileName).exists() || photoStore.file(p.fileName).exists())
            }
            val skipped = (orders.size - validOrders.size) + (photos.size - validPhotos.size)

            db.withTransaction {
                db.photoDao().deleteAll()
                db.orderDao().deleteAll()
                db.clientDao().deleteAll()
                db.clientDao().insertAll(clients)
                db.orderDao().insertAll(validOrders)
                db.photoDao().insertAll(validPhotos)
            }

            // Premjesti nove slike u stalni folder i očisti slike koje više nisu potrebne.
            staging.listFiles()?.forEach { src ->
                val dest = photoStore.file(src.name)
                if (!src.renameTo(dest)) {
                    src.copyTo(dest, overwrite = true)
                    src.delete()
                }
            }
            val keep = validPhotos.map { it.fileName }.toHashSet()
            photoStore.directory.listFiles()?.forEach { if (it.name !in keep) it.delete() }

            ImportResult(clients.size, validOrders.size, validPhotos.size, skipped)
        } finally {
            staging.deleteRecursively()
        }
    }

    // ---------- Čitanje pojedinačnih objekata ----------

    private fun readClient(r: JsonReader): Client {
        var id = 0L
        var name = ""
        var address = ""
        var phone = ""
        var note = ""
        var createdAt = System.currentTimeMillis()
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "id" -> id = r.nextLongOrNull() ?: 0L
                "name" -> name = r.nextStringOrNull().orEmpty()
                "address" -> address = r.nextStringOrNull().orEmpty()
                "phone" -> phone = r.nextStringOrNull().orEmpty()
                "note" -> note = r.nextStringOrNull().orEmpty()
                "createdAt" -> createdAt = r.nextLongOrNull() ?: createdAt
                else -> r.skipValue()
            }
        }
        r.endObject()
        return Client(id = id, name = name.ifBlank { "Bez naziva" }, address = address, phone = phone, note = note, createdAt = createdAt)
    }

    private fun readOrder(r: JsonReader): WorkOrder {
        var id = 0L
        var clientId = 0L
        var title = ""
        var description = ""
        var workDone = ""
        var type = OrderType.FIELD_WORK
        var category = Category.OTHER
        var priority = Priority.NORMAL
        var status = OrderStatus.NOT_STARTED
        var materials = ""
        var billing = Billing.UNDEFINED
        var paid = false
        var paidAmount: Double? = null
        var currency = Currency.BAM
        var createdAt = System.currentTimeMillis()
        var completedAt: Long? = null
        var updatedAt = createdAt
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "id" -> id = r.nextLongOrNull() ?: 0L
                "clientId" -> clientId = r.nextLongOrNull() ?: 0L
                "title" -> title = r.nextStringOrNull().orEmpty()
                "description" -> description = r.nextStringOrNull().orEmpty()
                "workDone" -> workDone = r.nextStringOrNull().orEmpty()
                "type" -> type = enumOrDefault(r.nextStringOrNull(), OrderType.FIELD_WORK)
                "category" -> category = enumOrDefault(r.nextStringOrNull(), Category.OTHER)
                "priority" -> priority = enumOrDefault(r.nextStringOrNull(), Priority.NORMAL)
                "status" -> status = enumOrDefault(r.nextStringOrNull(), OrderStatus.NOT_STARTED)
                "materials" -> materials = r.nextStringOrNull().orEmpty()
                "billing" -> billing = enumOrDefault(r.nextStringOrNull(), Billing.UNDEFINED)
                "paid" -> paid = if (r.peek() == JsonToken.NULL) { r.nextNull(); false } else r.nextBoolean()
                "paidAmount" -> paidAmount = if (r.peek() == JsonToken.NULL) { r.nextNull(); null } else r.nextDouble()
                "currency" -> currency = enumOrDefault(r.nextStringOrNull(), Currency.BAM)
                "createdAt" -> createdAt = r.nextLongOrNull() ?: createdAt
                "completedAt" -> completedAt = r.nextLongOrNull()
                "updatedAt" -> updatedAt = r.nextLongOrNull() ?: updatedAt
                else -> r.skipValue()
            }
        }
        r.endObject()
        return WorkOrder(
            id = id, clientId = clientId, title = title.ifBlank { "Bez naslova" },
            description = description, workDone = workDone, type = type, category = category,
            priority = priority, status = status, materials = materials, billing = billing,
            paid = paid, paidAmount = if (paid) paidAmount else null, currency = currency,
            createdAt = createdAt, completedAt = completedAt, updatedAt = updatedAt,
        )
    }

    private fun readPhoto(r: JsonReader, staging: File): OrderPhoto? {
        var id = 0L
        var orderId = 0L
        var fileName = ""
        var createdAt = System.currentTimeMillis()
        var data: String? = null
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "id" -> id = r.nextLongOrNull() ?: 0L
                "orderId" -> orderId = r.nextLongOrNull() ?: 0L
                "fileName" -> fileName = File(r.nextStringOrNull().orEmpty()).name
                "createdAt" -> createdAt = r.nextLongOrNull() ?: createdAt
                "data" -> data = r.nextStringOrNull()
                else -> r.skipValue()
            }
        }
        r.endObject()
        if (fileName.isBlank()) return null
        val payload = data
        if (payload != null) {
            val bytes = try {
                Base64.decode(payload, Base64.DEFAULT)
            } catch (e: IllegalArgumentException) {
                return null
            }
            File(staging, fileName).writeBytes(bytes)
        }
        return OrderPhoto(id = id, orderId = orderId, fileName = fileName, createdAt = createdAt)
    }

    private fun JsonReader.nextStringOrNull(): String? =
        if (peek() == JsonToken.NULL) { nextNull(); null } else nextString()

    private fun JsonReader.nextLongOrNull(): Long? =
        if (peek() == JsonToken.NULL) { nextNull(); null } else nextLong()

    private inline fun JsonReader.readArray(block: () -> Unit) {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return
        }
        beginArray()
        while (hasNext()) block()
        endArray()
    }

    companion object {
        const val FORMAT = "tehnalog-backup"
        const val VERSION = 1
    }
}
