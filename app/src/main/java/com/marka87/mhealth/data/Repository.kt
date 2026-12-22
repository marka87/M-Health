package com.marka87.mhealth.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import com.marka87.mhealth.domain.*
import javax.inject.Inject

enum class Theme { SYSTEM, LIGHT, DARK }
data class Settings(val theme: Theme = Theme.SYSTEM, val demo: Boolean = false)

private val Context.settings by preferencesDataStore("settings")
private val themeKey = stringPreferencesKey("theme")
private val demoKey = booleanPreferencesKey("demo")

data class Dashboard(
    val recent: Map<Stream, List<Reading>> = emptyMap(),
    val completed: Map<Stream, Long?> = emptyMap()
)

class Repository @Inject constructor(
    @ApplicationContext context: Context,
    private val database: HealthDatabase
) {
    private val store = context.settings
    val settings = store.data.map { preferences ->
        Settings(Theme.entries.find { it.name == preferences[themeKey] } ?: Theme.SYSTEM,
            preferences[demoKey] ?: false)
    }

    fun dashboard(): Flow<Dashboard> {
        val dao = database.imports()
        val recent = combine(Stream.entries.map { stream ->
            dao.recent(stream).map { rows -> stream to rows.map { it.reading } }
        }) { entries: Array<Pair<Stream, List<Reading>>> -> entries.associate { it } }
        return recent.combine(dao.cursors()) { readings, cursors ->
            Dashboard(readings, cursors.associate { it.stream to it.completedAt })
        }
    }

    suspend fun importStream(stream: Stream, remote: RemoteStream) {
        check(!settings.first().demo)
        synchronize(remote, RoomStream(database, stream), System::currentTimeMillis)
    }

    suspend fun theme(theme: Theme) { store.edit { it[themeKey] = theme.name } }
    suspend fun demo(enabled: Boolean) { store.edit { it[demoKey] = enabled } }
}
