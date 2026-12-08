package com.tehnalog.app.ui.orders

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.SettingsStore
import com.tehnalog.app.data.db.OrderListItem
import com.tehnalog.app.data.db.OrderPhoto
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.util.ReportFormatter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class OrderDetailState(
    val item: OrderListItem? = null,
    val photos: List<OrderPhoto> = emptyList(),
    val loaded: Boolean = false,
)

class OrderDetailViewModel(
    private val repo: Repository,
    private val settings: SettingsStore,
    val orderId: Long,
) : ViewModel() {

    val state: StateFlow<OrderDetailState> = combine(
        repo.observeOrderItem(orderId),
        repo.observePhotos(orderId),
    ) { item, photos -> OrderDetailState(item, photos, loaded = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailState())

    var message by mutableStateOf<String?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    fun showMessage(text: String) {
        message = text
    }

    fun consumeMessage() {
        message = null
    }

    fun setStatus(status: OrderStatus) {
        viewModelScope.launch { repo.setStatus(orderId, status) }
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            busy = true
            val added = repo.addPhotosFromUris(orderId, uris)
            busy = false
            message = when {
                added == 0 -> "Fotografije nije moguće dodati."
                added < uris.size -> "Dodato $added od ${uris.size} fotografija."
                else -> if (added == 1) "Fotografija dodata." else "Dodato fotografija: $added"
            }
        }
    }

    fun createCameraTarget(): Pair<File, Uri> = repo.photos.createCameraTarget()

    fun onCameraResult(file: File, success: Boolean) {
        viewModelScope.launch {
            if (success && file.exists() && file.length() > 0) {
                busy = true
                val added = repo.addPhotosFromUris(orderId, listOf(Uri.fromFile(file)))
                busy = false
                message = if (added == 1) "Fotografija dodata." else "Fotografiju nije moguće sačuvati."
            }
            file.delete()
        }
    }

    fun deletePhoto(photo: OrderPhoto) {
        viewModelScope.launch { repo.deletePhoto(photo) }
    }

    fun deleteOrder(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteOrder(orderId)
            onDone()
        }
    }

    fun photoFile(photo: OrderPhoto): File = repo.photos.file(photo.fileName)
    fun photoUri(photo: OrderPhoto): Uri = repo.photos.uriFor(photo.fileName)
    fun allPhotoUris(): List<Uri> = state.value.photos.map { photoUri(it) }

    fun reportText(): String? {
        val s = state.value
        val item = s.item ?: return null
        return ReportFormatter.format(item, s.photos.size, settings.technicianName.value)
    }
}
