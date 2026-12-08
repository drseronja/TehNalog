@file:OptIn(ExperimentalMaterial3Api::class)

package com.tehnalog.app.ui.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tehnalog.app.data.model.Billing
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.ui.components.ChoiceChips
import com.tehnalog.app.ui.components.ClientPickerSheet
import com.tehnalog.app.ui.components.ConfirmDialog
import com.tehnalog.app.ui.components.DatePickerModal
import com.tehnalog.app.ui.components.FieldLabel
import com.tehnalog.app.ui.components.StatusButtons
import com.tehnalog.app.ui.theme.badgeColor
import com.tehnalog.app.util.Dates

@Composable
fun OrderEditScreen(
    vm: OrderEditViewModel,
    onBack: () -> Unit,
    onSaved: (Long, Boolean) -> Unit,
) {
    val form = vm.form
    val clients by vm.clients.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var datePickerFor by remember { mutableStateOf<DateField?>(null) }

    val tryBack: () -> Unit = {
        if (vm.dirty) {
            confirmDiscard = true
        } else {
            onBack()
        }
    }
    BackHandler(enabled = vm.dirty) { confirmDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (vm.isNew) "Novi nalog" else "Izmena naloga #${vm.orderId}",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = tryBack) { Icon(Icons.Filled.Close, contentDescription = "Zatvori") }
                },
                actions = {
                    TextButton(onClick = { vm.save(onSaved) }, enabled = !vm.saving) {
                        Text("SAČUVAJ", fontWeight = FontWeight.Bold)
                    }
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
            // ---- Klijent ----
            FieldLabel("Klijent *")
            val clientError = vm.showErrors && form.clientId == null
            OutlinedCard(
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    if (clientError) 2.dp else 1.dp,
                    if (clientError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            form.clientName.ifBlank { "Izaberi klijenta" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (form.clientId != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (form.clientId != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (form.clientAddress.isNotBlank()) {
                            Text(form.clientAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Filled.ArrowDropDown, null)
                }
            }
            if (clientError) {
                Text("Izaberite ili dodajte klijenta.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // ---- Naslov ----
            val titleError = vm.showErrors && form.title.isBlank()
            OutlinedTextField(
                value = form.title,
                onValueChange = { v -> vm.update { it.copy(title = v) } },
                label = { Text("Naslov / kratak opis zahteva *") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Naslov je obavezan.") }
                } else {
                    null
                },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            FieldLabel("Tip naloga")
            ChoiceChips(OrderType.entries, form.type, { it.label }, { t -> vm.update { it.copy(type = t) } })

            FieldLabel("Kategorija")
            ChoiceChips(Category.entries, form.category, { it.label }, { c -> vm.update { it.copy(category = c) } })

            FieldLabel("Prioritet")
            ChoiceChips(
                options = Priority.entries,
                selected = form.priority,
                label = { it.label },
                onSelect = { p -> vm.update { it.copy(priority = p) } },
                selectedColor = { it.badgeColor() },
            )

            FieldLabel("Status")
            StatusButtons(status = form.status, onChange = vm::setStatus)

            OutlinedTextField(
                value = form.description,
                onValueChange = { v -> vm.update { it.copy(description = v) } },
                label = { Text("Detaljan opis problema") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.workDone,
                onValueChange = { v -> vm.update { it.copy(workDone = v) } },
                label = { Text("Šta je urađeno") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.materials,
                onValueChange = { v -> vm.update { it.copy(materials = v) } },
                label = { Text("Utrošen materijal / delovi") },
                placeholder = { Text("npr. 2x kamera 4MP, 30 m UTP kabla, napajanje 12V") },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            FieldLabel("Obračun")
            ChoiceChips(Billing.entries, form.billing, { it.label }, { b -> vm.update { it.copy(billing = b) } })

            // ---- Naplaćeno ----
            FieldLabel("Naplaćeno")
            ChoiceChips(
                options = listOf(false, true),
                selected = form.paid,
                label = { if (it) "Da" else "Ne" },
                onSelect = { p -> vm.update { it.copy(paid = p) } },
                selectedColor = { if (it) Color(0xFF15803D) else Color(0xFF64748B) },
            )
            if (form.paid) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = form.paidAmountText,
                        onValueChange = { v ->
                            val clean = v.filter { it.isDigit() || it == ',' || it == '.' }
                            vm.update { it.copy(paidAmountText = clean) }
                        },
                        label = { Text("Naplaćeni iznos *") },
                        placeholder = { Text("npr. 150,00") },
                        isError = vm.amountError,
                        supportingText = if (vm.amountError) {
                            { Text("Unesite iznos.") }
                        } else {
                            null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    Column(Modifier.padding(top = 4.dp)) {
                        ChoiceChips(
                            options = Currency.entries,
                            selected = form.currency,
                            label = { it.label },
                            onSelect = { c -> vm.update { it.copy(currency = c) } },
                            modifier = Modifier.width(150.dp),
                        )
                    }
                }
            }

            FieldLabel("Datumi")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { datePickerFor = DateField.CREATED },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.Event, null)
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("Kreiran", style = MaterialTheme.typography.labelSmall)
                        Text(Dates.date(form.createdAt))
                    }
                }
                OutlinedButton(
                    onClick = { datePickerFor = DateField.COMPLETED },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.Event, null)
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("Završen", style = MaterialTheme.typography.labelSmall)
                        Text(form.completedAt?.let { Dates.date(it) } ?: "—")
                    }
                }
            }
            if (form.completedAt != null) {
                TextButton(onClick = vm::clearCompletedDate) { Text("Ukloni datum završetka") }
            }

            Button(
                onClick = { vm.save(onSaved) },
                enabled = !vm.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(Icons.Filled.Save, null)
                Spacer(Modifier.width(8.dp))
                Text("Sačuvaj nalog", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPicker) {
        ClientPickerSheet(
            clients = clients,
            onDismiss = { showPicker = false },
            onPick = { c ->
                vm.selectClient(c)
                showPicker = false
            },
            onQuickAdd = { name, address, phone ->
                vm.quickAddClient(name, address, phone) { showPicker = false }
            },
        )
    }

    datePickerFor?.let { field ->
        DatePickerModal(
            initialMillis = if (field == DateField.CREATED) form.createdAt else (form.completedAt ?: System.currentTimeMillis()),
            onDismiss = { datePickerFor = null },
            onConfirm = { millis -> vm.setDate(field, millis) },
        )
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
