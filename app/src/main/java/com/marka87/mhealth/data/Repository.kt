package com.marka87.mhealth.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject

enum class Theme { SYSTEM, LIGHT, DARK }
data class Settings(val theme: Theme = Theme.SYSTEM, val demo: Boolean = false)

private val Context.settings by preferencesDataStore("settings")
private val themeKey = stringPreferencesKey("theme")
private val demoKey = booleanPreferencesKey("demo")

class Repository @Inject constructor(
    @ApplicationContext context: Context,
    private val database: HealthDatabase
) {
    private val store = context.settings
    val settings = store.data.map { preferences ->
        Settings(Theme.entries.find { it.name == preferences[themeKey] } ?: Theme.SYSTEM,
            preferences[demoKey] ?: false)
    }

    fun latest() = database.health().latest().map { it?.toDomain() }

    suspend fun theme(theme: Theme) { store.edit { it[themeKey] = theme.name } }
    suspend fun demo(enabled: Boolean) { store.edit { it[demoKey] = enabled } }
}
