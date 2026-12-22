package com.marka87.mhealth.ui

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.launch
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import com.marka87.mhealth.data.Theme
import com.marka87.mhealth.data.exerciseLabel
import com.marka87.mhealth.domain.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HealthTheme(theme: Theme, content: @Composable () -> Unit) {
    val dark = when (theme) {
        Theme.SYSTEM -> isSystemInDarkTheme()
        Theme.LIGHT -> false
        Theme.DARK -> true
    }
    val colors = if (dark) darkColorScheme(
        primary = Color(0xFFB4DB90), onPrimary = Color(0xFF193708),
        surface = Color(0xFF171B15), tertiary = Color(0xFFFFB68F)
    ) else lightColorScheme(
        primary = Color(0xFF386124), surface = Color(0xFFF9FAF3),
        tertiary = Color(0xFF903F17)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

private enum class Page(val title: String, val empty: String = "", val example: String = "") {
    Overview("Übersicht", "Noch keine Messungen", "6.480 Schritte"),
    Health("Gesundheit", "Noch keine Messungen", "Puls · 72 bpm"),
    Sleep("Schlaf", "Keine Schlafdaten", "Letzte Nacht · 7 h 25 min"),
    Activities("Aktivitäten", "Keine Aktivitäten", "Spaziergang · 35 min"),
    Cycling("Radfahren", "Die Radübersicht folgt später", "Flussweg · 18 km"),
    Trends("Trends", "Trends folgen später", "Diese Woche · 42.700 Schritte"),
    Insights("Einblicke", "Auswertungen folgen später", "Häufigste Aktivität · Gehen"),
    Sources("Datenquellen"), Settings("Einstellungen")
}

@Composable
fun Home(state: ScreenState, model: AppViewModel) {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    fun go(page: Page) {
        nav.navigate(page.name) {
            popUpTo(Page.Overview.name)
            launchSingleTop = true
        }
    }
    val menu: @Composable () -> Unit = {
        Column(Modifier.width(242.dp).verticalScroll(rememberScrollState()).padding(12.dp)) {
            Text("M-Health", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall)
            Page.entries.forEach { page ->
                NavigationDrawerItem(
                    label = { Text(page.title) },
                    selected = current == page.name,
                    onClick = {
                        go(page)
                        scope.launch { drawer.close() }
                    }
                )
            }
        }
    }
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            val wide = maxWidth >= 760.dp
            val body: @Composable () -> Unit = {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!wide) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { scope.launch { drawer.open() } }) { Text("☰  Menü") }
                            Text("M-Health", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (state.settings.demo) {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text("DEMO · Fiktive Daten", Modifier.fillMaxWidth().padding(12.dp))
                        }
                    }
                    NavHost(nav, Page.Overview.name, Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                        Page.entries.forEach { page ->
                            composable(page.name) {
                                Column(
                                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text(page.title, style = MaterialTheme.typography.headlineLarge)
                                    when {
                                        state.loading -> CircularProgressIndicator()
                                        state.error -> {
                                            Text("Lokaler Speicher nicht verfügbar. Bitte Speicherplatz prüfen.")
                                            Button(onClick = model::retry) { Text("Erneut versuchen") }
                                        }
                                        page == Page.Settings -> Preferences(state, model)
                                        page == Page.Sources -> Sources(model, state)
                                        else -> {
                                            Readings(page, state)
                                            Button(onClick = { go(Page.Sources) }) { Text("Datenquellen und Import") }
                                            TextButton(onClick = { go(Page.Settings) }) {
                                                Text(if (state.settings.demo) "Demo verwalten" else "Demo ausprobieren")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (wide) Row { menu(); VerticalDivider(); Box(Modifier.weight(1f)) { body() } }
            else ModalNavigationDrawer(
                drawerState = drawer,
                drawerContent = { ModalDrawerSheet { menu() } }
            ) { body() }
        }
    }
}

@Composable
private fun Preferences(state: ScreenState, model: AppViewModel) {
    Text("Darstellung", style = MaterialTheme.typography.titleMedium)
    Theme.entries.forEach { theme ->
        Row(Modifier.fillMaxWidth().selectable(state.settings.theme == theme, role = Role.RadioButton) { model.theme(theme) },
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(state.settings.theme == theme, onClick = null)
            Text(when (theme) { Theme.SYSTEM -> "System"; Theme.LIGHT -> "Hell"; Theme.DARK -> "Dunkel" })
        }
    }
    HorizontalDivider()
    Text("Demomodus", style = MaterialTheme.typography.titleMedium)
    Text("Zeigt erfundene Beispiele. Der Import ist pausiert, Berechtigungen bleiben echt.")
    Switch(state.settings.demo, onCheckedChange = { model.demo(it) },
        enabled = !model.sync.collectAsStateWithLifecycle().value.running)
}

private val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm:ss")
fun timestamp(ms: Long) = formatter.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

@Composable
private fun Readings(page: Page, state: ScreenState) {
    if (state.settings.demo) {
        Text("Beispiel · ${page.example}", style = MaterialTheme.typography.titleLarge)
        return
    }
    val streams = when (page) {
        Page.Overview -> Stream.entries
        Page.Health -> listOf(Stream.STEPS, Stream.PULSE)
        Page.Sleep -> listOf(Stream.SLEEP)
        Page.Activities -> listOf(Stream.EXERCISE)
        else -> emptyList()
    }
    if (streams.isEmpty()) Text(page.empty)
    else Text("Gerätezeit · Schritte pro Intervall. Quellen werden getrennt angezeigt.")
    for (stream in streams) {
        val google = state.dashboard.recent[stream].orEmpty()
        val huawei = state.dashboard.huawei[stream].orEmpty()
        val limit = if (page == Page.Overview) 1 else 10
        val records = (google.take(limit) + huawei.take(limit)).sortedByDescending { it.start }
        Text(stream.label, style = MaterialTheme.typography.titleLarge)
        if (records.isEmpty()) Text("Noch keine Einträge importiert")
        for (row in records) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val label = when (stream) {
                        Stream.STEPS -> "${row.value} Schritte"
                        Stream.PULSE -> "${row.value} bpm"
                        Stream.SLEEP -> row.title ?: "Schlafprotokoll"
                        Stream.EXERCISE -> row.title?.takeIf { it.isNotBlank() } ?: exerciseLabel(row.exerciseType)
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium,
                        color = if (stream == Stream.EXERCISE) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary)
                    Text(timestamp(row.start) + if (row.start == row.end) "" else " bis ${timestamp(row.end)}")
                    Text(row.originPackage, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
