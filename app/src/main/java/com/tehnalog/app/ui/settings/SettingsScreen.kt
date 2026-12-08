@file:OptIn(ExperimentalMaterial3Api::class)

package com.tehnalog.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tehnalog.app.BuildConfig
import com.tehnalog.app.data.ThemeMode
import com.tehnalog.app.ui.components.ChoiceChips
import com.tehnalog.app.ui.components.ConfirmDialog
import com.tehnalog.app.ui.components.InfoRow
import com.tehnalog.app.ui.components.SectionCard
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.util.Dates
import com.tehnalog.app.util.Money

@Composable
fun SettingsScreen(vm: SettingsViewModel, bottomBar: @Composable () -> Unit) {
    val theme by vm.themeMode.collectAsStateWithLifecycle()
    val includePhotos by vm.includePhotos.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmImport by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refreshStats() }
    LaunchedEffect(vm.message) {
        val msg = vm.message
        if (msg != null) {
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Long)
            vm.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) vm.exportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) vm.importBackup(uri) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(title = { Text("Podešavanja", fontWeight = FontWeight.Bold) }) },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

            SectionCard(title = "Izgled", icon = Icons.Filled.Palette) {
                Text("Tema aplikacije", style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(ThemeMode.entries, theme, { it.label }, vm::setTheme)
            }

            SectionCard(title = "Izveštaj", icon = Icons.Filled.Person) {
                OutlinedTextField(
                    value = vm.technicianName,
                    onValueChange = vm::setTechnician,
                    label = { Text("Ime servisera / firma") },
                    supportingText = { Text("Dodaje se na kraj izveštaja koji se dijeli.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard(title = "Backup i prenos podataka", icon = Icons.Filled.Backup) {
                Text(
                    "Svi podaci se čuvaju samo na ovom telefonu. Redovno pravite backup (npr. sačuvajte ga na Google Drive ili pošaljite sebi mailom) – njime prenosite podatke i na novi telefon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Uključi fotografije u backup", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Fajl je veći, ali sadrži i sve slike.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = includePhotos, onCheckedChange = vm::setIncludePhotos)
                }
                Button(
                    onClick = { exportLauncher.launch("TehNalog_backup_${Dates.fileStamp()}.json") },
                    enabled = !vm.busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.FileUpload, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Izvezi backup (JSON)")
                }
                OutlinedButton(
                    onClick = { confirmImport = true },
                    enabled = !vm.busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.FileDownload, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Uvezi backup")
                }
            }

            SectionCard(title = "Podaci na uređaju", icon = Icons.Filled.Storage) {
                val s = vm.stats
                if (s != null) {
                    InfoRow("Klijenti", "${s.clients}")
                    InfoRow("Nalozi", "${s.orders} (otvoreno ${s.openOrders})")
                    InfoRow("Fotografije", "${s.photos}")
                    InfoRow("Naplaćeno BAM", Money.format(s.paidBam, Currency.BAM))
                    InfoRow("Naplaćeno EUR", Money.format(s.paidEur, Currency.EUR))
                } else {
                    Text("Učitavanje…")
                }
            }

            SectionCard(title = "O aplikaciji", icon = Icons.Filled.Info) {
                InfoRow("Verzija", BuildConfig.VERSION_NAME)
                Text(
                    "TehNalog radi potpuno offline. Aplikacija ne traži nikakve dozvole, ne koristi internet i ne šalje podatke nikome.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmImport) {
        ConfirmDialog(
            title = "Uvesti backup?",
            text = "Uvoz ZAMJENJUJE sve trenutne klijente, naloge i fotografije podacima iz backup fajla. Ako niste sigurni, prvo izvezite trenutno stanje.",
            confirmLabel = "Izaberi fajl",
            onConfirm = {
                confirmImport = false
                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
            },
            onDismiss = { confirmImport = false },
        )
    }
}
