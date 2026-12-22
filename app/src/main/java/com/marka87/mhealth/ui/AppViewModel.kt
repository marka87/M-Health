package com.marka87.mhealth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marka87.mhealth.data.*
import com.marka87.mhealth.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class ScreenState(
    val settings: Settings = Settings(),
    val dashboard: Dashboard = Dashboard(),
    val loading: Boolean = true,
    val error: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
fun displayState(settings: Flow<Settings>, latest: () -> Flow<Dashboard>) =
    settings.flatMapLatest { prefs ->
        if (prefs.demo) flowOf(ScreenState(prefs, loading = false))
        else latest().map { ScreenState(prefs, it, loading = false) }
    }

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: Repository,
    private val connect: HealthConnect
) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    private val saveFailed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = refresh.flatMapLatest {
        displayState(repository.settings, repository::dashboard)
            .catch { emit(ScreenState(loading = false, error = true)) }
    }.combine(saveFailed) { state, failed -> if (failed) state.copy(error = true) else state }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ScreenState())

    private val status = MutableStateFlow(Availability(Access.CHECKING))
    val access = status.asStateFlow()
    private var check: Job? = null

    fun checkAccess() {
        check?.cancel()
        status.value = Availability(Access.CHECKING)
        check = viewModelScope.launch { status.value = connect.check() }
    }

    private val progress = MutableStateFlow(ImportStatus())
    val sync = progress.asStateFlow()

    fun importHuawei(files: List<android.net.Uri>) {
        if (files.isEmpty() || progress.value.running || state.value.settings.demo) return
        progress.value = ImportStatus(running = true, huawei = true)
        viewModelScope.launch {
            var count = 0
            var failed = 0
            for (file in files) {
                try {
                    val rows = withContext(Dispatchers.IO) { repository.importHuawei(file) }
                    if (rows == 0) failed++ else count += rows
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed++
                }
            }
            val message = "Verarbeitete Einträge: $count." + if (failed == 0) "" else
                " $failed Datei(en) ohne passende Daten oder nicht lesbar. Bitte ZIP entpacken und einzelne JSON-Dateien auswählen."
            progress.value = ImportStatus(message = message, huawei = true)
        }
    }

    fun syncNow() {
        val allowed = status.value.allowed
        if (allowed.isEmpty() || progress.value.running || state.value.settings.demo) return
        progress.value = ImportStatus(running = true)
        viewModelScope.launch {
            val failures = mutableListOf<String>()
            for (stream in allowed) {
                try {
                    withContext(Dispatchers.IO) { repository.importStream(stream, connect.remote(stream)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failures.add(stream.label)
                }
            }
            progress.value = ImportStatus(message = if (failures.isEmpty()) "Aktualisierung abgeschlossen."
                else "Import unvollständig: ${failures.joinToString()}. Zugriff prüfen und erneut versuchen.")
            checkAccess()
        }
    }

    fun retry() {
        saveFailed.value = false
        refresh.update { it + 1 }
    }

    fun theme(theme: Theme) = save { repository.theme(theme) }
    fun demo(enabled: Boolean) = save { repository.demo(enabled) }

    private fun save(action: suspend () -> Unit) = viewModelScope.launch {
        try {
            action()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            saveFailed.value = true
        }
    }
}

data class ImportStatus(val running: Boolean = false, val message: String? = null, val huawei: Boolean = false)
