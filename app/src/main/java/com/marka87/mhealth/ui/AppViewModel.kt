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
    val latest: HealthMeasurement? = null,
    val loading: Boolean = true,
    val error: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
fun displayState(settings: Flow<Settings>, latest: () -> Flow<HealthMeasurement?>) =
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
        displayState(repository.settings, repository::latest)
            .catch { emit(ScreenState(loading = false, error = true)) }
    }.combine(saveFailed) { state, failed -> if (failed) state.copy(error = true) else state }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ScreenState())

    private val status = MutableStateFlow(Access.CHECKING)
    val access = status.asStateFlow()
    private var check: Job? = null

    fun checkAccess() {
        check?.cancel()
        status.value = Access.CHECKING
        check = viewModelScope.launch { status.value = connect.check() }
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
