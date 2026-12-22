package com.marka87.mhealth.ui

import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marka87.mhealth.data.PROVIDER
import com.marka87.mhealth.data.permission
import com.marka87.mhealth.domain.*

private const val NOTICE = "M-Health liest auf Wunsch Schritte, Herzfrequenz, Schlaf und Aktivitäten. " +
    "Die Daten bleiben lokal. Ein Widerruf in Health Connect stoppt neue Zugriffe. " +
    "Gespeicherte Einträge bleiben sichtbar. Zum Löschen die App-Daten in Android löschen."

@Composable
fun Privacy(close: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text("M-Health · Datenschutz", style = MaterialTheme.typography.headlineMedium)
            Text(NOTICE, Modifier.padding(vertical = 16.dp))
            Button(onClick = close) { Text("Schließen") }
        }
    }
}

@Composable
fun Sources(model: AppViewModel, state: ScreenState) {
    val context = LocalContext.current
    val availability by model.access.collectAsStateWithLifecycle()
    val access = availability.access
    val progress by model.sync.collectAsStateWithLifecycle()
    var launchFailed by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { model.checkAccess() }

    fun launch(action: () -> Unit) {
        launchFailed = runCatching { action() }.isFailure
    }

    Text("Berechtigungen und manueller Import", style = MaterialTheme.typography.titleMedium)
    HuaweiImport(model, state, progress)
    sources(access).filterNot { it.kind == SourceKind.HUAWEI_HEALTH }.forEach { source ->
        if (source.supportsPermissionCheck) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(source.name, style = MaterialTheme.typography.titleLarge)
                    Text(when (source.access) {
                        Access.CHECKING -> "Verfügbarkeit wird geprüft …"
                        Access.UNSUPPORTED -> "Auf diesem Gerät oder Profil nicht verfügbar"
                        Access.INSTALL_OR_UPDATE -> "Installation oder Aktualisierung erforderlich"
                        Access.NO_ACCESS -> "Noch keine Leserechte"
                        Access.GRANTED -> "Freigegeben: ${availability.allowed.size} von 4"
                        Access.ERROR -> "Prüfung fehlgeschlagen"
                        Access.FILE_IMPORT -> "Dateiimport"
                        Access.PLANNED -> "Geplant"
                    })
                    Text(NOTICE)
                    if (state.settings.demo) {
                        Text("Im Demomodus ist der Import deaktiviert.")
                    } else {
                        Text("Beim ersten Import laden wir bis zu 29 Tage. Nach längerer Pause kann ein Neuimport nötig sein. Dabei entfallen ältere lokale Einträge des jeweiligen Typs.")
                        for (stream in Stream.entries) {
                            HorizontalDivider()
                            Text(stream.label, style = MaterialTheme.typography.titleMedium)
                            val last = state.dashboard.completed[stream]?.let(::timestamp) ?: "–"
                            Text("Letzter erfolgreicher Abgleich: $last")
                            if (stream in availability.allowed) {
                                Text("Lesen erlaubt")
                            } else if (access == Access.GRANTED || access == Access.NO_ACCESS) {
                                OutlinedButton(onClick = { launch { request.launch(setOf(stream.permission)) } },
                                    enabled = !progress.running) { Text("${stream.label} freigeben") }
                            }
                        }
                        Button(onClick = model::syncNow,
                            enabled = !progress.running && availability.allowed.isNotEmpty()) {
                            Text(if (progress.running && !progress.huawei) "Import läuft …" else "Jetzt aktualisieren")
                        }
                        if (!progress.huawei) progress.message?.let { Text(it) }
                    }
                    if (access == Access.GRANTED || access == Access.NO_ACCESS) {
                        OutlinedButton(onClick = {
                            launch { context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
                        }) { Text("Berechtigungen verwalten") }
                    }
                    if (access == Access.INSTALL_OR_UPDATE) {
                        Button(onClick = {
                            launch { context.startActivity(Intent(Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=$PROVIDER"))) }
                        }) { Text("Play Store öffnen") }
                    }
                    if (launchFailed) Text("Aktion nicht verfügbar. Bitte Android-Einstellungen prüfen.",
                        color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { launchFailed = false; model.checkAccess() }) { Text("Erneut prüfen") }
                }
            }
        } else {
            Text(source.name, style = MaterialTheme.typography.titleMedium)
            Text(if (source.kind == SourceKind.BOSCH_EBIKE) "In Prüfung · Nicht verfügbar"
                else "Geplant · Nicht verfügbar")
            HorizontalDivider()
        }
    }
}

@Composable
private fun HuaweiImport(model: AppViewModel, state: ScreenState, progress: ImportStatus) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        model.importHuawei(it)
    }
    var unavailable by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Huawei Health", style = MaterialTheme.typography.titleLarge)
            Text("Dateiimport · Ohne Google und ohne automatische Verbindung zur Uhr")
            Text("Synchronisiere deine Uhr mit Huawei Health. Fordere im Datenschutzbereich deiner HUAWEI ID eine Kopie deiner Gesundheitsdaten an.")
            Text("Entpacke geschützte Archive auf deinem Gerät. Wähle JSON-Dateien aus Health detail data, Motion path detail data oder Sample sequence data. Auch unverschlüsselte ZIPs sind möglich.")
            Text("Je nach Export: Puls, Schlaf, Training und Trainingsschritte. Keine Tageswerte aus Excel. Die Daten bleiben auf deinem Gerät.")
            val last = state.dashboard.lastHuawei
            Text(if (last == null) "Noch kein Import" else "Letzter Import: ${timestamp(last)}")
            if (state.settings.demo) {
                Text("Zum Import den Demomodus ausschalten.")
            } else {
                Button(enabled = !progress.running, onClick = {
                    unavailable = runCatching { picker.launch(arrayOf("*/*")) }.isFailure
                }) {
                    Text(if (progress.running && progress.huawei) "Huawei-Import läuft …" else "Huawei-Dateien auswählen")
                }
                if (unavailable) Text("Dateiauswahl nicht verfügbar.")
                if (progress.huawei) progress.message?.let { Text(it) }
            }
        }
    }
}
