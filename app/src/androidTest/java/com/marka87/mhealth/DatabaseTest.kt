package com.marka87.mhealth

import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import com.marka87.mhealth.data.*
import com.marka87.mhealth.domain.Provenance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    @Test fun reopenPreservesOriginalRecordings() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("reopen.db")
        suspend fun withDatabase(block: suspend (HealthDatabase) -> Unit) {
            val db = Room.databaseBuilder(context, HealthDatabase::class.java, "reopen.db").build()
            try { block(db) } finally { db.close() }
        }
        val first = RecordingRow("one", Provenance("watch", 200), 50, null, "ride", null, null, null)
        val second = first.copy(id = "two", origin = Provenance("bike", 250), startMillis = 60)
        withDatabase { database ->
            assertNull(database.health().latest().first())
            database.health().insert(first, second)
        }
        withDatabase { database ->
            assertEquals(listOf(first, second), database.health().recordings("ride").first())
        }
    }
}
