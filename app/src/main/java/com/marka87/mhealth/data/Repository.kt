package com.marka87.mhealth.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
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
    val completed: Map<Stream, Long?> = emptyMap(),
    val huawei: Map<Stream, List<Reading>> = emptyMap(),
    val lastHuawei: Long? = null
)

class Repository @Inject constructor(
    @ApplicationContext context: Context,
    private val database: HealthDatabase
) {
    private val resolver = context.contentResolver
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
        val huawei = combine(Stream.entries.map { stream ->
            dao.huawei(stream).map { rows -> stream to rows.map { it.reading } }
        }) { entries: Array<Pair<Stream, List<Reading>>> -> entries.associate { it } }
        return combine(recent, dao.cursors(), huawei, dao.lastHuawei()) { readings, cursors, watch, last ->
            Dashboard(readings, cursors.associate { it.stream to it.completedAt }, watch, last)
        }
    }

    suspend fun importHuawei(uri: Uri): Int {
        check(!settings.first().demo)
        require(uri.scheme == "content")
        val now = System.currentTimeMillis()
        return requireNotNull(resolver.openInputStream(uri)).use { input ->
            database.withTransaction {
                val batch = mutableListOf<HuaweiRow>()
                var count = 0
                readHuawei(input, now) {
                    batch.add(HuaweiRow(it))
                    count++
                    if (batch.size == 500) {
                        database.imports().saveHuawei(batch)
                        batch.clear()
                    }
                }
                if (batch.isNotEmpty()) database.imports().saveHuawei(batch)
                count
            }
        }
    }

    suspend fun importStream(stream: Stream, remote: RemoteStream) {
        check(!settings.first().demo)
        synchronize(remote, RoomStream(database, stream), System::currentTimeMillis)
    }

    suspend fun theme(theme: Theme) { store.edit { it[themeKey] = theme.name } }
    suspend fun demo(enabled: Boolean) { store.edit { it[demoKey] = enabled } }
}
