package com.marka87.mhealth.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.*
import androidx.health.connect.client.changes.*
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.ZoneOffset
import com.marka87.mhealth.domain.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

const val PROVIDER = "com.google.android.apps.healthdata"
private val Stream.type get() = when (this) {
    Stream.STEPS -> StepsRecord::class
    Stream.PULSE -> HeartRateRecord::class
    Stream.SLEEP -> SleepSessionRecord::class
    Stream.EXERCISE -> ExerciseSessionRecord::class
}
val Stream.permission get() = HealthPermission.getReadPermission(type)
data class Availability(val access: Access, val allowed: Set<Stream> = emptySet())

class HealthConnect @Inject constructor(@ApplicationContext private val context: Context) {
    fun remote(stream: Stream): RemoteStream = ConnectStream(HealthConnectClient.getOrCreate(context), stream)

    suspend fun check(): Availability = withContext(Dispatchers.IO) {
        try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> {
                    val granted = HealthConnectClient.getOrCreate(context)
                        .permissionController.getGrantedPermissions()
                    val allowed = Stream.entries.filter { it.permission in granted }.toSet()
                    Availability(if (allowed.isEmpty()) Access.NO_ACCESS else Access.GRANTED, allowed)
                }
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Availability(Access.INSTALL_OR_UPDATE)
                else -> Availability(Access.UNSUPPORTED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            Availability(Access.NO_ACCESS)
        } catch (_: Exception) {
            Availability(Access.ERROR)
        }
    }
}

internal fun Record.toReplacement(importedAt: Long): Replacement {
    val id = metadata.id
    require(id.isNotBlank())
    fun reading(stream: Stream, start: Instant, end: Instant, from: ZoneOffset?, to: ZoneOffset?) =
        Reading(stream, id, 0, metadata.dataOrigin.packageName, importedAt,
            start.toEpochMilli(), end.toEpochMilli(), from?.totalSeconds, to?.totalSeconds)
    val rows = when (this) {
        is StepsRecord -> listOf(reading(Stream.STEPS, startTime, endTime, startZoneOffset, endZoneOffset).copy(value = count, unit = "steps"))
        is HeartRateRecord -> samples.mapIndexed { index, point ->
            reading(Stream.PULSE, point.time, point.time, null, null).copy(sample = index,
                value = point.beatsPerMinute, unit = "bpm")
        }
        is SleepSessionRecord -> listOf(reading(Stream.SLEEP, startTime, endTime, startZoneOffset, endZoneOffset).copy(title = title))
        is ExerciseSessionRecord -> listOf(reading(Stream.EXERCISE, startTime, endTime, startZoneOffset, endZoneOffset).copy(title = title, exerciseType = exerciseType))
        else -> error("Unexpected record")
    }
    return Replacement(id, rows)
}

private class ConnectStream(val client: HealthConnectClient, val stream: Stream) : RemoteStream {
    override suspend fun token() =
        client.getChangesToken(ChangesTokenRequest(setOf(stream.type)))

    override suspend fun snapshot(since: Long, until: Long, save: suspend (List<Replacement>) -> Unit) {
        val window = TimeRangeFilter.between(Instant.ofEpochMilli(since), Instant.ofEpochMilli(until))
        var page: String? = null
        do {
            val result = client.readRecords(ReadRecordsRequest(
                stream.type, window, pageSize = 100, pageToken = page
            ))
            val time = System.currentTimeMillis()
            save(result.records.map { it.toReplacement(time) })
            page = result.pageToken
        } while (page != null)
    }

    override suspend fun changes(token: String): Delta? {
        val result = client.getChanges(token)
        if (result.changesTokenExpired) return null
        val time = System.currentTimeMillis()
        val updates = result.changes.map {
            when (it) {
                is DeletionChange -> Replacement(it.recordId, emptyList())
                is UpsertionChange -> it.record.toReplacement(time)
                else -> error("Unknown change")
            }
        }
        return Delta(updates, result.nextChangesToken, result.hasMore)
    }
}

fun exerciseLabel(type: Int?) = when (type) {
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Radfahren"
    ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Heimtrainer"
    ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Wandern"
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Laufen"
    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Laufband"
    ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Gehen"
    ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Krafttraining"
    ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER,
    ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Schwimmen"
    else -> "Training · Typ $type"
}
