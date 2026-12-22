package com.marka87.mhealth.data

import androidx.room.*
import com.marka87.mhealth.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(primaryKeys = ["id"])
data class SourceRow(@Embedded val source: DataSource)

@Entity(primaryKeys = ["id"], indices = [Index("sourceId")])
data class MeasurementRow(
    val id: String,
    val observedAtMillis: Long,
    val offsetSeconds: Int?,
    val metric: String,
    val value: Double?,
    val unit: String?,
    @Embedded val origin: Provenance
) {
    fun toDomain() = HealthMeasurement(id, observedAtMillis, offsetSeconds, metric, value, unit, origin)
}

@Entity(primaryKeys = ["id"])
data class ActivityRow(@Embedded val activity: Activity)

@Entity(primaryKeys = ["id"], indices = [Index("activityId"), Index("sourceId")])
data class RecordingRow(
    val id: String,
    @Embedded val origin: Provenance,
    val startMillis: Long,
    val endMillis: Long?,
    val activityId: String?,
    val riderWorkJoules: Double?,
    val motorWorkJoules: Double?,
    val batteryEnergyWh: Double?
) {
    fun toDomain() = ActivityRecording(id, origin, startMillis, endMillis, activityId,
        riderWorkJoules, motorWorkJoules, batteryEnergyWh)
}

@Entity(primaryKeys = ["id"])
data class BicycleRow(@Embedded val bicycle: BicycleProfile)

@Dao
interface HealthDao {
    @Query("SELECT * FROM MeasurementRow ORDER BY observedAtMillis DESC LIMIT 1")
    fun latest(): Flow<MeasurementRow?>

    @Query("SELECT * FROM RecordingRow WHERE activityId = :activityId ORDER BY startMillis")
    fun recordings(activityId: String): Flow<List<RecordingRow>>

    @Insert
    suspend fun insert(vararg measurements: MeasurementRow)

    @Insert
    suspend fun insert(vararg recordings: RecordingRow)

    @Insert
    suspend fun insert(source: SourceRow)

    @Insert
    suspend fun insert(activity: ActivityRow)

    @Insert
    suspend fun insert(bicycle: BicycleRow)
}

@Database(
    entities = [SourceRow::class, MeasurementRow::class, ActivityRow::class,
        RecordingRow::class, BicycleRow::class, ImportRow::class, CursorRow::class, HuaweiRow::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun health(): HealthDao
    abstract fun imports(): ImportDao
}
