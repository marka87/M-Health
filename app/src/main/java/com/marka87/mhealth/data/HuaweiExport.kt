package com.marka87.mhealth.data

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.marka87.mhealth.domain.Reading
import com.marka87.mhealth.domain.Stream
import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private val sleepStages = mapOf(
    "PROFESSIONAL_SLEEP_SHALLOW" to "Leichtschlaf",
    "PROFESSIONAL_SLEEP_DEEP" to "Tiefschlaf",
    "PROFESSIONAL_SLEEP_DREAM" to "REM-Schlaf",
    "PROFESSIONAL_SLEEP_WAKE" to "Wachphase",
    "PROFESSIONAL_SLEEP_NOON" to "Mittagsschlaf"
)

private fun String?.millis(): Long? = when (val t = this?.toLongOrNull() ?: 0L) {
    in 946684800L..4102444799L -> t * 1000
    in 946684800000L..4102444799999L -> t
    else -> null
}

private fun String?.whole() = this?.toBigDecimalOrNull()?.let {
    if (it.scale() in -10..10) runCatching { it.longValueExact() }.getOrNull() else null
}

private typealias Fields = MutableMap<String, String>

private fun Fields.readings(now: Long): List<Reading> {
    val key = get("key")
    val session = get("type") == "700013"
    val start = get(if (session) "fallAsleepTime" else "startTime").millis() ?: return emptyList()
    val pulse = key == "DATA_POINT_DYNAMIC_HEARTRATE" || key == "DYNAMIC_HEART_RATE"
    val end = get(if (session) "wakeupTime" else "endTime").millis()
        ?: if (pulse) start else return emptyList()
    if (end < start || (!pulse && start == end)) return emptyList()
    val sport = get("sportType")?.toIntOrNull()
    val id = get("recordId")?.takeIf { it.isNotBlank() }
        ?: "${key ?: sport ?: "sleep"}:$start:$end"
    fun row(stream: Stream, value: Long? = null, unit: String? = null, title: String? = null) =
        Reading(stream, id, 0, "Huawei Health", now, start, end, null, null, value, unit, title,
            if (stream == Stream.EXERCISE) sport else null)
    return when {
        pulse -> listOfNotNull(get("value").whole()?.takeIf { it in 1..300 }?.let {
            row(Stream.PULSE, it, "bpm")
        })
        key in sleepStages -> listOf(row(Stream.SLEEP, title = sleepStages[key]))
        session -> listOf(row(Stream.SLEEP, title = "Schlafprotokoll"))
        sport != null -> buildList {
            add(row(Stream.EXERCISE, title = "Huawei-Training · Typ $sport"))
            get("totalSteps").whole()?.takeIf { it >= 0 }?.let { add(row(Stream.STEPS, it, "steps")) }
        }
        else -> emptyList()
    }
}

// Read only selected fields. GPS tracks, account information and unrelated metrics are skipped.
private val fields = setOf("key", "value", "type", "recordId", "startTime", "endTime",
    "sportType", "totalSteps", "fallAsleepTime", "wakeupTime")

private suspend fun JsonReader.record(now: Long, emit: suspend (Reading) -> Unit, depth: Int = 0) {
    currentCoroutineContext().ensureActive()
    require(depth <= 3)
    if (peek() != JsonToken.BEGIN_OBJECT) {
        skipValue()
        return
    }
    val data = mutableMapOf<String, String>()
    beginObject()
    while (hasNext()) {
        val name = nextName()
        when {
            name in fields && (peek() == JsonToken.STRING || peek() == JsonToken.NUMBER) -> {
                val raw = nextString()
                if (raw.length <= 256) data[name] = raw
            }
            (name == "samplePoints" || name == "motionPathData") && peek() == JsonToken.BEGIN_ARRAY -> {
                beginArray()
                while (hasNext()) record(now, emit, depth + 1)
                endArray()
            }
            name == "summaryData" && peek() == JsonToken.STRING -> {
                val summary = nextString()
                if (summary.trimStart().startsWith("{")) {
                    JsonReader(summary.reader()).use { reader ->
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val field = reader.nextName()
                            if (field in setOf("sportType", "totalSteps", "fallAsleepTime", "wakeupTime")
                                && reader.peek() in listOf(JsonToken.STRING, JsonToken.NUMBER)) {
                                data[field] = reader.nextString()
                            } else reader.skipValue()
                        }
                        reader.endObject()
                    }
                }
            }
            else -> skipValue()
        }
    }
    endObject()
    for (reading in data.readings(now)) emit(reading)
}

private suspend fun parseJson(input: InputStream, now: Long, emit: suspend (Reading) -> Unit) {
    val reader = JsonReader(input.reader(Charsets.UTF_8))
    // Older motion path exports contain unquoted keys in partTimeMap.
    reader.isLenient = true
    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
        reader.beginArray()
        while (reader.hasNext()) reader.record(now, emit)
        reader.endArray()
    } else reader.record(now, emit)
    require(reader.peek() == JsonToken.END_DOCUMENT)
}

private class Limited(input: InputStream) : FilterInputStream(input) {
    private var remaining = 256L * 1024 * 1024
    override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
        val count = super.read(bytes, offset, length)
        if (count > 0) remaining -= count
        require(remaining >= 0)
        return count
    }
}

internal suspend fun readHuawei(input: InputStream, now: Long, emit: suspend (Reading) -> Unit) {
    val buffer = input.buffered()
    buffer.mark(2)
    val archive = buffer.read() == 80 && buffer.read() == 75
    buffer.reset()
    if (!archive) return parseJson(Limited(buffer), now, emit)
    ZipInputStream(buffer).use { zip ->
        val limited = Limited(zip)
        val discard = ByteArray(8192)
        var count = 0
        while (true) {
            val entry = zip.nextEntry ?: break
            require(++count <= 2000)
            if (entry.name.endsWith(".json", ignoreCase = true)) parseJson(limited, now, emit)
            while (limited.read(discard) >= 0) currentCoroutineContext().ensureActive()
        }
    }
}
