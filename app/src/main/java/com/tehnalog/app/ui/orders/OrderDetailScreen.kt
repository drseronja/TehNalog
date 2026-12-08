@file:OptIn(ExperimentalMaterial3Api::class)

package com.tehnalog.app.ui.orders

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tehnalog.app.ui.components.ConfirmDialog
import com.tehnalog.app.ui.components.EmptyState
import com.tehnalog.app.ui.components.InfoRow
import com.tehnalog.app.ui.components.PhotoViewer
import com.tehnalog.app.ui.components.PriorityBadge
import com.tehnalog.app.ui.components.SectionCard
import com.tehnalog.app.ui.components.StatusButtons
import com.tehnalog.app.util.Dates
import com.tehnalog.app.util.Money
import com.tehnalog.app.util.ShareUtils
import java.io.File

private const val MAX_PICK = 20

@Composable
fun OrderDetailScreen(
    vm: OrderDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenClient: (Long) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var viewerIndex by rememberSaveable { mutableIntStateOf(-1) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(vm.message) {
        val msg = vm.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (path != null) vm.onCameraResult(File(path), ok)
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK),
    ) { uris -> vm.addPhotos(uris) }

    val openCamera: () -> Unit = {
        val (file, uri) = vm.createCameraTarget()
        pendingCameraPath = file.absolutePath
        try {
            cameraLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingCameraPath = null
            vm.showMessage("Nije pronađena aplikacija za kameru.")
        }
    }
    val openGallery: () -> Unit = {
        try {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (e: ActivityNotFoundException) {
            vm.showMessage("Nije pronađena galerija.")
        }
    }
    val copyReport: () -> Unit = {
        vm.reportText()?.let {
            ShareUtils.copyToClipboard(context, it)
            vm.showMessage("Izveštaj kopiran.")
        }
    }
    val shareReport: () -> Unit = {
        vm.reportText()?.let {
            if (!ShareUtils.shareText(context, it, "Nalog #${vm.orderId}")) vm.showMessage("Nema aplikacije za dijeljenje.")
        }
    }
    val shareWithPhotos: () -> Unit = {
        vm.reportText()?.let {
            if (!ShareUtils.shareWithPhotos(context, it, "Nalog #${vm.orderId}", vm.allPhotoUris())) {
                vm.showMessage("Nema aplikacije za dijeljenje.")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Nalog #${vm.orderId}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazad")
                    }
                },
                actions = {
                    if (state.item != null) {
                        IconButton(onClick = { onEdit(vm.orderId) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Izmeni")
                        }
                        IconButton(onClick = shareReport) {
                            Icon(Icons.Filled.Share, contentDescription = "Podeli izveštaj")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Još")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Kopiraj izveštaj") },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                                    onClick = { menuOpen = false; copyReport() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Podeli sa fotografijama") },
                                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, null) },
                                    onClick = { menuOpen = false; shareWithPhotos() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Obriši nalog", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; confirmDelete = true },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        val item = state.item
        if (item == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                if (state.loaded) EmptyState(Icons.Filled.Info, "Nalog ne postoji ili je obrisan.")
                else CircularProgressIndicator()
            }
            return@Scaffold
        }
        val o = item.order

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

            // Naslov + status
            SectionCard(title = null) {
                Text(o.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityBadge(o.priority)
                    Text(
                        "${o.type.label} · ${o.category.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                StatusButtons(status = o.status, onChange = vm::setStatus)
            }

            // Klijent
            SectionCard(title = "Klijent", icon = Icons.Filled.Person) {
                Text(
                    item.clientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onOpenClient(o.clientId) },
                )
                if (item.clientAddress.isNotBlank()) {
                    ActionLine(Icons.Filled.Map, item.clientAddress) {
                        if (!ShareUtils.openMap(context, item.clientAddress)) vm.showMessage("Nema aplikacije za mape.")
                    }
                }
                if (item.clientPhone.isNotBlank()) {
                    ActionLine(Icons.Filled.Phone, item.clientPhone) {
                        if (!ShareUtils.dial(context, item.clientPhone)) vm.showMessage("Nema aplikacije za pozive.")
                    }
                }
                OutlinedButton(onClick = { onOpenClient(o.clientId) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.History, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Istorija naloga klijenta")
                }
            }

            // Detalji
            SectionCard(title = "Detalji", icon = Icons.Filled.Info) {
                InfoRow("Tip", o.type.label)
                InfoRow("Kategorija", o.category.label)
                InfoRow("Prioritet", o.priority.label)
                InfoRow("Obračun", o.billing.label)
                InfoRow(
                    "Naplaćeno",
                    if (o.paid) "DA" + (o.paidAmount?.let { " – " + Money.format(it, o.currency) } ?: "") else "NE",
                )
                InfoRow("Otvoren", Dates.dateTime(o.createdAt))
                InfoRow("Završen", o.completedAt?.let { Dates.dateTime(it) } ?: "—")
            }

            TextSection("Opis problema", o.description)
            TextSection("Šta je urađeno", o.workDone)
            TextSection("Utrošen materijal / delovi", o.materials)

            // Fotografije
            SectionCard(title = "Fotografije (${state.photos.size})", icon = Icons.Filled.PhotoLibrary) {
                if (state.photos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(state.photos, key = { _, p -> p.id }) { index, p ->
                            AsyncImage(
                                model = vm.photoFile(p),
                                contentDescription = "Fotografija ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewerIndex = index },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = openCamera,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Kamera")
                    }
                    FilledTonalButton(
                        onClick = openGallery,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Galerija")
                    }
                }
            }

            // Izvještaj
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = copyReport,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.ContentCopy, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Kopiraj")
                }
                Button(
                    onClick = shareReport,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.Share, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Podeli izveštaj")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (viewerIndex >= 0) {
        PhotoViewer(
            photos = state.photos,
            startIndex = viewerIndex,
            fileFor = vm::photoFile,
            onDismiss = { viewerIndex = -1 },
            onDelete = vm::deletePhoto,
            onShare = { p ->
                if (!ShareUtils.shareImage(context, vm.photoUri(p))) vm.showMessage("Nema aplikacije za dijeljenje.")
            },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Obrisati nalog?",
            text = "Nalog #${vm.orderId} i sve njegove fotografije biće trajno obrisani.",
            confirmLabel = "Obriši",
            onConfirm = {
                confirmDelete = false
                vm.deleteOrder(onBack)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun TextSection(title: String, text: String) {
    SectionCard(title = title) {
        Text(
            text.ifBlank { "—" },
            style = MaterialTheme.typography.bodyLarge,
            color = if (text.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ActionLine(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}
