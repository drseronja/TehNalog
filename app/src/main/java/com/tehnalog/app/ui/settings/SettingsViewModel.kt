package com.tehnalog.app.ui.settings

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tehnalog.app.data.BackupManager
import com.tehnalog.app.data.DbStats
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.SettingsStore
import com.tehnalog.app.data.ThemeMode
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repo: Repository,
    private val backup: BackupManager,
    private val settings: SettingsStore,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val includePhotos: StateFlow<Boolean> = settings.includePhotosInBackup

    var technicianName by mutableStateOf(settings.technicianName.value)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var stats by mutableStateOf<DbStats?>(null)
        private set

    init {
        refreshStats()
    }

    fun refreshStats() {
        viewModelScope.launch { stats = repo.stats() }
    }

    fun setTheme(mode: ThemeMode) = settings.setThemeMode(mode)
    fun setIncludePhotos(include: Boolean) = settings.setIncludePhotosInBackup(include)

    fun setTechnician(name: String) {
        technicianName = name
        settings.setTechnicianName(name)
    }

    fun consumeMessage() {
        message = null
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            busy = true
            message = try {
                val r = backup.exportBackup(uri, includePhotos.value)
                "Backup sačuvan: ${r.clients} klijenata, ${r.orders} naloga, ${r.photos} fotografija."
            } catch (e: Exception) {
                "Greška pri izvozu: ${e.message ?: "nepoznata greška"}"
            }
            busy = false
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            busy = true
            message = try {
                val r = backup.importBackup(uri)
                buildString {
                    append("Uvezeno: ${r.clients} klijenata, ${r.orders} naloga, ${r.photos} fotografija.")
                    if (r.skipped > 0) append(" Preskočeno neispravnih stavki: ${r.skipped}.")
                }
            } catch (e: Exception) {
                "Greška pri uvozu: ${e.message ?: "nepoznata greška"}"
            }
            busy = false
            refreshStats()
        }
    }
}
