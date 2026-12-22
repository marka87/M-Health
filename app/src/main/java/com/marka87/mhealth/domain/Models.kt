package com.marka87.mhealth.domain

enum class SourceKind(val label: String) {
    HEALTH_CONNECT("Health Connect"), HUAWEI_HEALTH("Huawei Health"),
    SAMSUNG_HEALTH("Samsung Health"), BOSCH_EBIKE("Bosch eBike"),
    FIT("FIT"), GPX("GPX"), TCX("TCX"), BLUETOOTH("Bluetooth"), MANUAL("Manuelle Eingabe")
}

enum class Access { CHECKING, UNSUPPORTED, INSTALL_OR_UPDATE, NO_ACCESS, GRANTED, ERROR, FILE_IMPORT, PLANNED }

data class DataSource(
    val id: String,
    val kind: SourceKind,
    val name: String,
    val access: Access,
    val supportsPermissionCheck: Boolean
)

fun sources(healthAccess: Access) = SourceKind.entries.map { kind ->
    val supported = kind == SourceKind.HEALTH_CONNECT
    val access = when (kind) {
        SourceKind.HEALTH_CONNECT -> healthAccess
        SourceKind.HUAWEI_HEALTH -> Access.FILE_IMPORT
        else -> Access.PLANNED
    }
    DataSource(kind.name, kind, kind.label, access, supported)
}

data class Provenance(
    val sourceId: String,
    val importedAtMillis: Long,
    val externalId: String? = null,
    val originPackage: String? = null
)

data class HealthMeasurement(
    val id: String,
    val observedAtMillis: Long,
    val offsetSeconds: Int?,
    val metric: String,
    val value: Double?,
    val unit: String?,
    val origin: Provenance
)

enum class Category {
    WALKING, RUNNING, CYCLING, MOUNTAIN_BIKING, ELECTRIC_CYCLING,
    ELECTRIC_MOUNTAIN_BIKING, INDOOR_CYCLING, OTHER
}

data class Activity(
    val id: String,
    val category: Category,
    val startMillis: Long,
    val endMillis: Long?,
    val bicycleId: String? = null,
    val title: String? = null,
    val distanceMeters: Double? = null
)

data class ActivityRecording(
    val id: String,
    val origin: Provenance,
    val startMillis: Long,
    val endMillis: Long?,
    val activityId: String? = null,
    val riderWorkJoules: Double? = null,
    val motorWorkJoules: Double? = null,
    val batteryEnergyWh: Double? = null
)

enum class BicycleKind { CONVENTIONAL, ELECTRIC }
data class BicycleProfile(val id: String, val name: String, val kind: BicycleKind, val brand: String? = null)
