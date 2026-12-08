package org.tidepool.sdk.database.entity.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.json.Json
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.data.BolusDataDto
import org.tidepool.sdk.dto.data.InsulinFormulationDto
import org.tidepool.sdk.dto.data.OriginDto
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration.Companion.milliseconds

@Entity(tableName = "bolus_data")
data class BolusDataEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    override var id: String,
    @ColumnInfo(name = "type")
    override var type: String,
    @ColumnInfo(name = "time")
    override var time: Long? = null,
    @ColumnInfo(name = "annotations")
    override var annotations: String? = null, // JSON string
    @ColumnInfo(name = "associations")
    override var associations: String? = null, // JSON string
    @ColumnInfo(name = "clock_drift_offset")
    override var clockDriftOffset: Long? = null, // Duration in milliseconds
    @ColumnInfo(name = "conversion_offset")
    override var conversionOffset: Long? = null, // Duration in milliseconds
    @ColumnInfo(name = "data_set_id")
    override var dataSetId: String? = null,
    @ColumnInfo(name = "device_time")
    override var deviceTime: String? = null,
    @ColumnInfo(name = "notes")
    override var notes: String? = null, // JSON string
    @ColumnInfo(name = "time_zone")
    override var timeZone: String? = null, // TimeZone ID
    @ColumnInfo(name = "time_zone_offset")
    override var timeZoneOffset: Int?, // Duration in minutes

    @ColumnInfo(name = "sub_type")
    var subType: String = "normal",
    // Nullable since the v3->v4 migration rebuilt this column: iOS sends no deliveryContext for
    // a bolus without one.
    @ColumnInfo(name = "delivery_context")
    var deliveryContext: String? = null, // JSON string
    @ColumnInfo(name = "normal")
    var normal: Double? = null,
    @ColumnInfo(name = "expected_normal")
    var expectedNormal: Double? = null,
    // Kept so the upload replaces an earlier copy and a queued deletion can drop this one (see
    // DataRepositoryImpl), as for basal and food data.
    @ColumnInfo(name = "origin")
    var origin: String? = null, // JSON string
    @ColumnInfo(name = "insulin_formulation")
    var insulinFormulation: String? = null, // JSON string
    @ColumnInfo(name = "payload")
    var payload: String? = null, // JSON string
) : BaseDataEntity(
    id = id,
    type = type,
    time = time,
    annotations = annotations,
    associations = associations,
    clockDriftOffset = clockDriftOffset,
    conversionOffset = conversionOffset,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = notes,
    timeZone = timeZone,
    timeZoneOffset = timeZoneOffset,
)

fun BolusDataDto.toEntity() = BolusDataEntity(
    id = id,
    type = Json.encodeToString(type),
    time = time?.epochSeconds,
    annotations = Json.encodeToString(annotations),
    associations = Json.encodeToString(associations),
    clockDriftOffset = clockDriftOffset?.inWholeMilliseconds,
    conversionOffset = conversionOffset?.inWholeMilliseconds,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = Json.encodeToString(notes),
    timeZone = timeZone?.id,
    timeZoneOffset = timeZoneOffset,
    subType = Json.encodeToString(subType),
    deliveryContext = deliveryContext?.let { Json.encodeToString(it) },
    normal = normal,
    expectedNormal = expectedNormal,
    origin = origin?.let { Json.encodeToString(it) },
    insulinFormulation = insulinFormulation?.let { Json.encodeToString(it) },
    payload = payload?.let { Json.encodeToString(it) },
)

fun BolusDataEntity.toDto() = BolusDataDto(
    id = id,
    type = Json.decodeFromString(type),
    time = time?.let { Instant.fromEpochSeconds(it) },
    annotations = annotations
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString<List<Map<String, String>>>(it) },
    associations = associations
        ?.let { Json.decodeFromString<List<AssociationDto>>(it) }
        .orEmpty(),
    clockDriftOffset = clockDriftOffset?.milliseconds,
    conversionOffset = conversionOffset?.milliseconds,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = notes
        ?.let { Json.decodeFromString<List<String>>(it) }
        .orEmpty(),
    timeZone = timeZone?.let { TimeZone.getTimeZone(it) },
    timeZoneOffset = timeZoneOffset,
    subType = Json.decodeFromString(subType),
    deliveryContext = deliveryContext
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString(it) },
    normal = normal,
    expectedNormal = expectedNormal,
    origin = origin
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString<OriginDto>(it) },
    insulinFormulation = insulinFormulation
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString<InsulinFormulationDto>(it) },
    payload = payload
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString<BolusDataDto.PayloadDto>(it) },
)
