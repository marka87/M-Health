package com.marka87.mhealth

import com.marka87.mhealth.data.readHuawei
import com.marka87.mhealth.domain.Reading
import com.marka87.mhealth.domain.Stream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HuaweiTest {
    private val samples = """[{"samplePoints":[
        {"key":"DATA_POINT_DYNAMIC_HEARTRATE","startTime":1700000000000,"value":"71.0"},
        {"key":"PROFESSIONAL_SLEEP_DEEP","startTime":1700000000,"endTime":1700001000},
        {"key":"UNKNOWN","value":"1","startTime":1700000000}
    ]}]"""
    private val workout = """[{"motionPathData":[{"recordId":"watch123","sportType":8,
        "startTime":1700000000000,"endTime":1700001000000,"totalSteps":321}]}]"""

    private fun parse(bytes: ByteArray) = runBlocking {
        val result = mutableListOf<Reading>()
        readHuawei(bytes.inputStream(), 123) { result.add(it) }
        result
    }

    @Test fun pulseAndStagesKeepOriginalIntervals() {
        val rows = parse(samples.toByteArray())
        assertEquals(listOf(Stream.PULSE, Stream.SLEEP), rows.map { it.stream })
        assertEquals(71L, rows.first().value)
        assertEquals("Tiefschlaf", rows.last().title)
        assertEquals(1700001000000L, rows.last().end)
        assertEquals(rows, parse(samples.toByteArray()))
    }

    @Test fun nestedWorkoutPreservesIdAndSteps() {
        val rows = parse(workout.toByteArray())
        assertEquals(listOf(Stream.EXERCISE, Stream.STEPS), rows.map { it.stream })
        assertTrue(rows.all { it.externalId == "watch123" })
        assertEquals(321L, rows.last().value)
    }

    @Test fun summaryStringsProvideSessionsWithoutInventingSteps() {
        val json = """[
            {"recordId":"x","type":700013,"summaryData":"{\"fallAsleepTime\":1700000000,\"wakeupTime\":1700002000}"},
            {"recordId":"y","startTime":1700000000000,"endTime":1700000500000,"summaryData":"{\"sportType\":6}"}
        ]"""
        val rows = parse(json.toByteArray())
        assertEquals(listOf(Stream.SLEEP, Stream.EXERCISE), rows.map { it.stream })
        assertNull(rows.last().value)
    }

    @Test fun readsZipEntriesWithoutExtractingFiles() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((file, text) in mapOf("a/samples.json" to samples, "b/training.JSON" to workout,
                "notes.txt" to samples)) {
                zip.putNextEntry(ZipEntry(file))
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
        }
        assertEquals(4, parse(bytes.toByteArray()).size)
    }

    @Test fun ignoresInvalidTimeAndMissingValues() {
        val bad = """[{"key":"DYNAMIC_HEART_RATE","startTime":1700000000},
            {"sportType":3,"startTime":1700000200,"endTime":1700000000}]"""
        assertTrue(parse(bad.toByteArray()).isEmpty())
    }

    @Test fun incompleteFileFails() {
        assertThrows(Exception::class.java) { parse(samples.dropLast(2).toByteArray()) }
    }
}
