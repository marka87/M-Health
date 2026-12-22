package com.marka87.mhealth

import androidx.health.connect.client.records.*
import androidx.health.connect.client.records.metadata.Metadata
import com.marka87.mhealth.data.toReplacement
import com.marka87.mhealth.domain.*
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ImportTest {
    private val start = Instant.ofEpochMilli(1000)
    private val end = Instant.ofEpochMilli(5000)
    private val offset = ZoneOffset.ofHours(2)
    private val metadata = Metadata.manualEntryWithId("original")

    @Test fun stepsRetainIntervalAndSourceId() {
        val record = StepsRecord(start, offset, end, offset, 7L, metadata)
        val row = record.toReplacement(9000).readings.single()
        assertEquals("original", row.externalId)
        assertEquals(7L, row.value)
        assertEquals(7200, row.startOffsetSeconds)
        assertEquals(5000L, row.end)
        assertEquals(9000L, row.importedAt)
    }

    @Test fun separatePulseSamplesKeepTimesAndValues() {
        val record = HeartRateRecord(start, offset, end, offset, listOf(
            HeartRateRecord.Sample(start, 72), HeartRateRecord.Sample(start.plusSeconds(1), 81)
        ), metadata)
        val rows = record.toReplacement(9000).readings
        assertEquals(listOf(0, 1), rows.map { it.sample })
        assertEquals(listOf(72L, 81L), rows.map { it.value })
        assertEquals(listOf(1000L, 2000L), rows.map { it.start })
    }

    @Test fun sessionTypesRemainDistinct() {
        val sleep = SleepSessionRecord(start, offset, end, offset, metadata = metadata)
        val exercise = ExerciseSessionRecord(start, offset, end, offset,
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WALKING, metadata = metadata)
        assertEquals(Stream.SLEEP, sleep.toReplacement(9000).readings.single().stream)
        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
            exercise.toReplacement(9000).readings.single().exerciseType)
    }

    private class Store(var current: String? = null) : LocalStream {
        val commits = mutableListOf<Pair<String, Long?>>()
        override suspend fun token() = current
        override suspend fun replace(records: List<Replacement>) {}
        override suspend fun finishSnapshot(token: String) { current = token }
        override suspend fun apply(delta: Delta, completedAt: Long?) {
            current = delta.next
            commits.add(delta.next to completedAt)
        }
    }

    private class Source : RemoteStream {
        val events = mutableListOf<String>()
        override suspend fun token(): String { events.add("token"); return "initial" }
        override suspend fun snapshot(since: Long, until: Long, save: suspend (List<Replacement>) -> Unit) {
            assertEquals(29L * 86400000, until - since)
            events.add("snapshot")
        }
        override suspend fun changes(token: String): Delta? {
            events.add(token)
            return when (token) {
                "expired" -> null
                "denied" -> throw SecurityException()
                "initial" -> Delta(emptyList(), "page2", true)
                else -> Delta(emptyList(), "done", false)
            }
        }
    }

    @Test fun snapshotThenPagesThenIncrementalResume() = runBlocking {
        val store = Store()
        val source = Source()
        synchronize(source, store) { 123L }
        assertEquals(listOf("token", "snapshot", "initial", "page2"), source.events)
        assertEquals(listOf("page2" to null, "done" to 123L), store.commits)
        source.events.clear()
        synchronize(source, store) { 456L }
        assertEquals(listOf("done"), source.events)
    }

    @Test fun expiredTokenTriggersNewSnapshot() = runBlocking {
        val source = Source()
        synchronize(source, Store("expired")) { 100L }
        assertEquals(listOf("expired", "token", "snapshot", "initial", "page2"), source.events)
    }

    @Test fun deniedReadCannotAdvanceCheckpoint() {
        val store = Store("denied")
        assertThrows(SecurityException::class.java) {
            runBlocking { synchronize(Source(), store) { 123L } }
        }
        assertTrue(store.commits.isEmpty())
        assertEquals("denied", store.current)
    }
}
