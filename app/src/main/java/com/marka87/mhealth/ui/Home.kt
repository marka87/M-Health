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
    Overview("Overview", "No measurements yet", "6,480 steps"),
    Health("Health", "No health measurements", "Steps · 6,480"),
    Sleep("Sleep", "No sleep records", "Last night · 7 h 25 min"),
    Activities("Activities", "No activities recorded", "Morning walk · 35 min"),
    Cycling("Cycling", "No bicycle rides", "River trail · 18 km"),
    Trends("Trends", "Trends are planned for a later version", "Weekly steps · 42,700"),
    Insights("Insights", "Insights are planned for a later version", "Most frequent activity · Walking"),
    Sources("Data Sources"), Settings("Settings")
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
                            TextButton(onClick = { scope.launch { drawer.open() } }) { Text("☰  Menu") }
                            Text("M-Health", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (state.settings.demo) {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text("DEMO MODE · Fictional examples", Modifier.fillMaxWidth().padding(12.dp))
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
                                            Text("Local storage unavailable. Check available space and retry.")
                                            Button(onClick = model::retry) { Text("Retry") }
                                        }
                                        page == Page.Settings -> Preferences(state, model)
                                        page == Page.Sources -> Sources(model)
                                        else -> {
                                            val latest = state.latest?.takeIf {
                                                page == Page.Health || page == Page.Overview
                                            }
                                            val text = when {
                                                state.settings.demo -> "Example · ${page.example}"
                                                latest != null -> "${latest.metric} · ${latest.value ?: "Unknown"} ${latest.unit.orEmpty()}"
                                                else -> page.empty
                                            }
                                            Card(Modifier.fillMaxWidth()) {
                                                Text(text, Modifier.padding(24.dp),
                                                    color = if (page in listOf(Page.Activities, Page.Cycling))
                                                        MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.titleLarge)
                                            }
                                            Text("Version 0.1 checks access only. Data import and analysis are unavailable.")
                                            Button(onClick = { go(Page.Sources) }) { Text("Check data sources") }
                                            TextButton(onClick = { go(Page.Settings) }) {
                                                Text(if (state.settings.demo) "Manage demo mode" else "Explore demo mode")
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
    Text("Appearance", style = MaterialTheme.typography.titleMedium)
    Theme.entries.forEach { theme ->
        Row(Modifier.fillMaxWidth().selectable(state.settings.theme == theme, role = Role.RadioButton) { model.theme(theme) },
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(state.settings.theme == theme, onClick = null)
            Text(theme.name.lowercase().replaceFirstChar { it.uppercase() })
        }
    }
    HorizontalDivider()
    Text("Demo mode", style = MaterialTheme.typography.titleMedium)
    Text("Replace local views with fictional examples. No examples are saved to the database. Permission status stays real.")
    Switch(state.settings.demo, onCheckedChange = { model.demo(it) })
}
