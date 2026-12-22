package com.marka87.mhealth.ui

import android.content.Intent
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
import com.marka87.mhealth.data.readSteps
import com.marka87.mhealth.domain.*

private const val NOTICE = "M-Health requests read access to steps to check permission status. " +
    "Version 0.1 does not read or upload step records. Preferences stay on this device. " +
    "You can revoke access in Health Connect."

@Composable
fun Privacy(close: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text("M-Health privacy", style = MaterialTheme.typography.headlineMedium)
            Text(NOTICE, Modifier.padding(vertical = 16.dp))
            Button(onClick = close) { Text("Close") }
        }
    }
}

@Composable
fun Sources(model: AppViewModel) {
    val context = LocalContext.current
    val access by model.access.collectAsStateWithLifecycle()
    var launchFailed by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { model.checkAccess() }

    fun launch(action: () -> Unit) {
        launchFailed = runCatching { action() }.isFailure
    }

    Text("Live permission status · No synchronization", style = MaterialTheme.typography.titleMedium)
    sources(access).forEach { source ->
        if (source.supportsPermissionCheck) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(source.name, style = MaterialTheme.typography.titleLarge)
                    Text(when (source.access) {
                        Access.CHECKING -> "Checking availability…"
                        Access.UNSUPPORTED -> "Unavailable on this device or profile"
                        Access.INSTALL_OR_UPDATE -> "Installation or update required"
                        Access.NO_ACCESS -> "Step access not granted"
                        Access.GRANTED -> "Step read permission granted"
                        Access.ERROR -> "Unable to check access"
                        Access.PLANNED -> "Planned"
                    })
                    Text(NOTICE)
                    if (access == Access.NO_ACCESS) {
                        Button(onClick = { launch { request.launch(readSteps) } }) { Text("Request step access") }
                    }
                    if (access == Access.GRANTED || access == Access.NO_ACCESS) {
                        OutlinedButton(onClick = {
                            launch { context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
                        }) { Text("Manage permissions") }
                    }
                    if (access == Access.INSTALL_OR_UPDATE) {
                        Button(onClick = {
                            launch { context.startActivity(Intent(Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=$PROVIDER"))) }
                        }) { Text("Open Play Store") }
                    }
                    if (launchFailed) Text("Could not open this action. Check Health Connect in Android settings.",
                        color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { launchFailed = false; model.checkAccess() }) { Text("Check again") }
                }
            }
        } else {
            Text(source.name, style = MaterialTheme.typography.titleMedium)
            Text(if (source.kind == SourceKind.BOSCH_EBIKE) "Research only · Unavailable"
                else "Planned · Unavailable")
            HorizontalDivider()
        }
    }
}
