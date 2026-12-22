package com.marka87.mhealth

import com.marka87.mhealth.data.*
import com.marka87.mhealth.domain.*
import com.marka87.mhealth.ui.displayState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FoundationTest {
    private val origin = Provenance("watch", 1234, "remote-10", "org.example.watch")
    private val measurement = MeasurementRow("m", 100, -3600, "distance", 1.5, "mi", origin)

    @Test fun measurementRetainsOriginalTimeUnitAndSource() {
        assertEquals(HealthMeasurement("m", 100, -3600, "distance", 1.5, "mi", origin),
            measurement.toDomain())
        assertNull(measurement.copy(value = null).toDomain().value)
    }

    @Test fun linkingDoesNotOverwriteIndependentRecordingsOrInferEnergy() {
        val first = RecordingRow("r1", origin, 100, null, "ride", 42.0, null, null)
        val second = first.copy(id = "r2", origin = Provenance("bike", 1235), riderWorkJoules = null,
            motorWorkJoules = 50.0)
        val linked = listOf(first, second).map { it.toDomain() }.groupBy { it.activityId }
        val ride = linked.getValue("ride")
        assertEquals(listOf("watch", "bike"), ride.map { it.origin.sourceId })
        assertNull(ride.first().motorWorkJoules)
        assertNull(ride.last().riderWorkJoules)
        assertNull(ride.last().batteryEnergyWh)
    }

    @Test fun revocationChangesOnlyHealthConnect() {
        val before = sources(Access.GRANTED)
        val after = sources(Access.NO_ACCESS)
        assertEquals(9, after.map { it.id }.distinct().size)
        assertEquals(Access.NO_ACCESS, after.single { it.supportsPermissionCheck }.access)
        assertEquals(1, before.zip(after).count { it.first != it.second })
        assertEquals(Access.FILE_IMPORT, after.single { it.kind == SourceKind.HUAWEI_HEALTH }.access)
        assertEquals(7, after.count { it.access == Access.PLANNED })
    }

    @Test fun demoNeverQueriesRealStorage() = runBlocking {
        val state = displayState(flowOf(Settings(demo = true))) { error("Opened real data") }.first()
        assertTrue(state.settings.demo)
        assertTrue(state.dashboard.recent.isEmpty())
    }

    @Test fun defaultModeShowsOnlyStoredRecords() = runBlocking {
        val stored = Dashboard(completed = mapOf(Stream.STEPS to 123L))
        val state = displayState(flowOf(Settings())) { flowOf(stored) }.first()
        assertFalse(state.settings.demo)
        assertEquals(stored, state.dashboard)
    }
}
