@file:OptIn(ExperimentalMaterial3Api::class)

package com.tehnalog.app.ui.clients

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tehnalog.app.data.db.ClientWithStats
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.ui.components.ConfirmDialog
import com.tehnalog.app.ui.components.EmptyState
import com.tehnalog.app.ui.components.OrderCard
import com.tehnalog.app.ui.components.SearchField
import com.tehnalog.app.ui.components.SectionCard
import com.tehnalog.app.ui.theme.badgeColor
import com.tehnalog.app.util.ShareUtils
import kotlinx.coroutines.launch

// =====================================================================
// Lista klijenata
// =====================================================================

@Composable
fun ClientsScreen(
    vm: ClientsViewModel,
    bottomBar: @Composable () -> Unit,
    onOpenClient: (Long) -> Unit,
    onNewClient: () -> Unit,
) {
    val clients by vm.clients.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text("Klijenti" + (clients?.let { " (${it.size})" } ?: ""), fontWeight = FontWeight.Bold)
            })
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewClient,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Novi klijent") },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SearchField(
                value = vm.query,
                onValueChange = vm::updateQuery,
                placeholder = "Naziv, adresa, telefon…",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            val list = clients
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                list.isEmpty() -> EmptyState(
                    Icons.Filled.People,
                    if (vm.query.isBlank()) "Još nema klijenata" else "Nema rezultata",
                    "Klijenta možete dodati ovdje ili direktno pri pravljenju naloga.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.client.id }) { c ->
                        ClientCard(c, onClick = { onOpenClient(c.client.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientCard(item: ClientWithStats, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = item.client
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    initials(c.name),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.address.isNotBlank()) {
                    Text(c.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (c.phone.isNotBlank()) {
                    Text(c.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (item.openOrders > 0) {
                    Text(
                        "${item.openOrders} otvoreno",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = OrderStatus.IN_PROGRESS.badgeColor(),
                    )
                }
                Text(
                    "ukupno ${item.totalOrders}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

private fun initials(name: String): String =
    name.trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }

// =====================================================================
// Detalji klijenta + istorija naloga
// =====================================================================

@Composable
fun ClientDetailScreen(
    vm: ClientDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenOrder: (Long) -> Unit,
    onNewOrder: (Long) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    val notify: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(state.client?.name ?: "Klijent", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
                },
                actions = {
                    if (state.client != null) {
                        IconButton(onClick = { onEdit(vm.clientId) }) { Icon(Icons.Filled.Edit, "Izmeni") }
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Obriši") }
                    }
                },
            )
        },
    ) { padding ->
        val client = state.client
        if (client == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                if (state.loaded) EmptyState(Icons.Filled.Info, "Klijent ne postoji ili je obrisan.")
                else CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SectionCard(title = null) {
                    Text(client.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (client.address.isNotBlank()) {
                        FilledTonalButton(
                            onClick = { if (!ShareUtils.openMap(context, client.address)) notify("Nema aplikacije za mape.") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Map, null)
                            Spacer(Modifier.width(8.dp))
                            Text(client.address, modifier = Modifier.weight(1f), maxLines = 2)
                        }
                    }
                    if (client.phone.isNotBlank()) {
                        FilledTonalButton(
                            onClick = { if (!ShareUtils.dial(context, client.phone)) notify("Nema aplikacije za pozive.") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Phone, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Pozovi ${client.phone}", modifier = Modifier.weight(1f))
                        }
                    }
                    if (client.note.isNotBlank()) {
                        Text("Napomena o objektu", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(client.note, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Nalozi: ${state.allCount} ukupno · ${state.openCount} otvoreno",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Button(
                    onClick = { onNewOrder(client.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Novi nalog za ovog klijenta")
                }
            }
            item {
                Text(
                    "Istorija naloga",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (listOf<OrderStatus?>(null) + OrderStatus.entries).forEach { s ->
                        FilterChip(
                            selected = state.statusFilter == s,
                            onClick = { vm.setStatusFilter(s) },
                            label = { Text(s?.label ?: "Sve") },
                        )
                    }
                }
            }
            if (state.orders.isEmpty()) {
                item {
                    Text(
                        "Nema naloga.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
            items(state.orders, key = { it.order.id }) { item ->
                OrderCard(
                    item = item,
                    onClick = { onOpenOrder(item.order.id) },
                    onStatusChange = { s -> vm.changeStatus(item.order.id, s) },
                    showClient = false,
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Obrisati klijenta?",
            text = "Biće obrisan klijent \"${state.client?.name}\" i SVI njegovi nalozi (${state.allCount}) sa fotografijama. Ovo se ne može poništiti.",
            confirmLabel = "Obriši sve",
            onConfirm = {
                confirmDelete = false
                vm.delete(onBack)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

// =====================================================================
// Dodavanje / izmjena klijenta
// =====================================================================

@Composable
fun ClientEditScreen(
    vm: ClientEditViewModel,
    onBack: () -> Unit,
    onSaved: (Long, Boolean) -> Unit,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    BackHandler(enabled = vm.dirty) { confirmDiscard = true }
    val tryBack: () -> Unit = {
        if (vm.dirty) {
            confirmDiscard = true
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.isNew) "Novi klijent" else "Izmena klijenta", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = tryBack) { Icon(Icons.Filled.Close, "Zatvori") } },
                actions = {
                    TextButton(onClick = { vm.save(onSaved) }) { Text("SAČUVAJ", fontWeight = FontWeight.Bold) }
                },
            )
        },
    ) { padding ->
        if (!vm.loaded) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val nameError = vm.showErrors && vm.name.isBlank()
            OutlinedTextField(
                value = vm.name,
                onValueChange = { vm.name = it; vm.markDirty() },
                label = { Text("Naziv firme / ime i prezime *") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Naziv je obavezan.") }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vm.address,
                onValueChange = { vm.address = it; vm.markDirty() },
                label = { Text("Adresa / lokacija") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vm.phone,
                onValueChange = { vm.phone = it; vm.markDirty() },
                label = { Text("Kontakt telefon") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vm.note,
                onValueChange = { vm.note = it; vm.markDirty() },
                label = { Text("Napomena o objektu") },
                placeholder = { Text("npr. NVR u ormaru u podrumu, šifra alarma kod domara…") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { vm.save(onSaved) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(Icons.Filled.Save, null)
                Spacer(Modifier.width(8.dp))
                Text("Sačuvaj klijenta", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = "Odbaciti izmene?",
            text = "Unete izmene neće biti sačuvane.",
            confirmLabel = "Odbaci",
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}
