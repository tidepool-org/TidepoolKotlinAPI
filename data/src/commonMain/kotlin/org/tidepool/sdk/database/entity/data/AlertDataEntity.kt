package org.tidepool.sdk.database.entity.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.json.Json
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.data.AlertDataDto
import org.tidepool.sdk.dto.data.OriginDto
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration.Companion.milliseconds

@Entity(tableName = "alert_data")
data class AlertDataEntity(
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
    override var timeZoneOffset: Int? = null,

    @ColumnInfo(name = "name")
    var name: String? = null,
    @ColumnInfo(name = "priority")
    var priority: String? = null, // JSON string
    @ColumnInfo(name = "trigger")
    var trigger: String? = null, // JSON string
    @ColumnInfo(name = "trigger_delay")
    var triggerDelay: Int? = null, // Duration in seconds
    @ColumnInfo(name = "sound")
    var sound: String? = null, // JSON string
    @ColumnInfo(name = "sound_name")
    var soundName: String? = null,
    @ColumnInfo(name = "issued_time")
    var issuedTime: Long? = null, // Instant in epoch milliseconds, unlike time
    @ColumnInfo(name = "acknowledged_time")
    var acknowledgedTime: Long? = null, // Instant in epoch milliseconds, unlike time
    @ColumnInfo(name = "retracted_time")
    var retractedTime: Long? = null, // Instant in epoch milliseconds, unlike time
    @ColumnInfo(name = "origin")
    var origin: String? = null, // JSON string
    @ColumnInfo(name = "payload")
    var payload: String? = null, // JSON string, its metadata included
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

fun AlertDataDto.toEntity() = AlertDataEntity(
    id = id,
    type = Json.encodeToString(type),
    time = time?.epochSeconds,
    annotations = annotations?.let { Json.encodeToString(it) },
    associations = associations.let { Json.encodeToString(it) },
    clockDriftOffset = clockDriftOffset?.inWholeMilliseconds,
    conversionOffset = conversionOffset?.inWholeMilliseconds,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = notes.let { Json.encodeToString(it) },
    timeZone = timeZone?.id,
    timeZoneOffset = timeZoneOffset,
    name = name,
    priority = priority?.let { Json.encodeToString(it) },
    trigger = trigger?.let { Json.encodeToString(it) },
    triggerDelay = triggerDelay,
    sound = sound?.let { Json.encodeToString(it) },
    soundName = soundName,
    issuedTime = issuedTime?.toEpochMilliseconds(),
    acknowledgedTime = acknowledgedTime?.toEpochMilliseconds(),
    retractedTime = retractedTime?.toEpochMilliseconds(),
    origin = origin?.let { Json.encodeToString(it) },
    payload = payload?.let { Json.encodeToString(it) },
)

fun AlertDataEntity.toDto() = AlertDataDto(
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
    name = name,
    priority = priority?.takeUnless { it == "null" }?.let { Json.decodeFromString(it) },
    trigger = trigger?.takeUnless { it == "null" }?.let { Json.decodeFromString(it) },
    triggerDelay = triggerDelay,
    sound = sound?.takeUnless { it == "null" }?.let { Json.decodeFromString(it) },
    soundName = soundName,
    issuedTime = issuedTime?.let { Instant.fromEpochMilliseconds(it) },
    acknowledgedTime = acknowledgedTime?.let { Instant.fromEpochMilliseconds(it) },
    retractedTime = retractedTime?.let { Instant.fromEpochMilliseconds(it) },
    origin = origin?.takeUnless { it == "null" }?.let { Json.decodeFromString<OriginDto>(it) },
    payload = payload?.takeUnless { it == "null" }?.let { Json.decodeFromString<AlertDataDto.PayloadDto>(it) },
)
