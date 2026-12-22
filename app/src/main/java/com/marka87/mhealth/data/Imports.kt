package com.marka87.mhealth.data

import androidx.room.*
import com.marka87.mhealth.domain.*
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Entity(primaryKeys = ["stream", "externalId", "sample"], indices = [Index("stream", "start")])
data class ImportRow(@Embedded val reading: Reading, val generation: String)

@Entity
data class CursorRow(@PrimaryKey val stream: Stream, val token: String, val completedAt: Long?)

@Entity(primaryKeys = ["stream", "externalId", "sample"], indices = [Index("stream", "start")])
data class HuaweiRow(@Embedded val reading: Reading)

@Dao
interface ImportDao {
    @Upsert suspend fun saveHuawei(rows: List<HuaweiRow>)

    @Query("SELECT * FROM HuaweiRow WHERE stream = :stream ORDER BY start DESC, externalId LIMIT 10")
    fun huawei(stream: Stream): Flow<List<HuaweiRow>>

    @Query("SELECT MAX(importedAt) FROM HuaweiRow")
    fun lastHuawei(): Flow<Long?>

    @Query("SELECT * FROM ImportRow WHERE stream = :stream ORDER BY start DESC, externalId, sample LIMIT 10")
    fun recent(stream: Stream): Flow<List<ImportRow>>

    @Query("SELECT * FROM CursorRow")
    fun cursors(): Flow<List<CursorRow>>

    @Query("SELECT * FROM CursorRow WHERE stream = :stream")
    suspend fun cursor(stream: Stream): CursorRow?

    @Upsert suspend fun checkpoint(row: CursorRow)
    @Insert suspend fun add(rows: List<ImportRow>)

    @Query("DELETE FROM ImportRow WHERE stream = :stream AND externalId = :id")
    suspend fun remove(stream: Stream, id: String)

    @Query("DELETE FROM ImportRow WHERE stream = :stream AND generation != :generation")
    suspend fun prune(stream: Stream, generation: String)
}

class RoomStream(private val db: HealthDatabase, private val stream: Stream) : LocalStream {
    private val dao = db.imports()
    private val generation = UUID.randomUUID().toString()

    override suspend fun token() = dao.cursor(stream)?.token

    private suspend fun write(records: List<Replacement>) {
        for (record in records) {
            dao.remove(stream, record.id)
            if (record.readings.isNotEmpty()) dao.add(record.readings.map { ImportRow(it, generation) })
        }
    }

    override suspend fun replace(records: List<Replacement>) = db.withTransaction { write(records) }

    override suspend fun finishSnapshot(token: String) = db.withTransaction {
        dao.prune(stream, generation)
        dao.checkpoint(CursorRow(stream, token, null))
    }

    override suspend fun apply(delta: Delta, completedAt: Long?) = db.withTransaction {
        write(delta.records)
        dao.checkpoint(CursorRow(stream, delta.next, completedAt ?: dao.cursor(stream)?.completedAt))
    }
}
