package org.tidepool.sdk.database.entity.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import org.tidepool.sdk.deserialization.InstantSerializer
import org.tidepool.sdk.deserialization.TimeZoneSerializer
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.BloodGlucoseDto
import org.tidepool.sdk.dto.data.DosingDecisionDataDto
import org.tidepool.sdk.dto.data.OriginDto
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration.Companion.milliseconds

@Entity(tableName = "dosing_decision_data")
data class DosingDecisionDataEntity(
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

    @ColumnInfo(name = "reason")
    var reason: String = "",
    @ColumnInfo(name = "carbs_on_board")
    var carbsOnBoard: String? = null, // JSON string
    @ColumnInfo(name = "insulin_on_board")
    var insulinOnBoard: String? = null, // JSON string
    @ColumnInfo(name = "recommended_basal")
    var recommendedBasal: String? = null, // JSON string
    @ColumnInfo(name = "recommended_bolus")
    var recommendedBolus: String? = null, // JSON string
    @ColumnInfo(name = "requested_bolus")
    var requestedBolus: String? = null, // JSON string
    @ColumnInfo(name = "schedule_time_zone_offset")
    var scheduleTimeZoneOffset: Int? = null,
    @ColumnInfo(name = "units")
    var units: String = "", // JSON string
    @ColumnInfo(name = "smbg")
    var smbg: String? = null, // JSON string
    @ColumnInfo(name = "bg_historical")
    var bgHistorical: String? = null, // JSON string
    @ColumnInfo(name = "bg_forecast")
    var bgForecast: String? = null, // JSON string
    @ColumnInfo(name = "bg_target_schedule")
    var bgTargetSchedule: String? = null, // JSON string
    @ColumnInfo(name = "food")
    var food: String? = null, // JSON string
    @ColumnInfo(name = "original_food")
    var originalFood: String? = null, // JSON string
    @ColumnInfo(name = "warnings")
    var warnings: String? = null, // JSON string
    @ColumnInfo(name = "errors")
    var errors: String? = null, // JSON string
    // Without it an updated decision can't replace its earlier upload (the data set
    // deduplicates by origin), and a queued deletion can't drop a copy still waiting.
    @ColumnInfo(name = "origin")
    var origin: String? = null, // JSON string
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

/**
 * The configuration [toEntity] and [toDto] both use for the columns added in version 6 (smbg,
 * bgHistorical, bgForecast, bgTargetSchedule, food, originalFood, warnings and errors), so
 * encoding and decoding those cannot drift apart. The older columns still decode with the default
 * [Json], and [toEntity] still encodes `recommendedBasal` with it.
 *
 * `explicitNulls = false` is what lets the new nested types decode again: several of them (e.g.
 * `BloodGlucoseDto.StartTargetDto`) have nullable fields with no default, so a null the encoder
 * omitted would otherwise throw `MissingFieldException` on the way back in. The serializers
 * module has to be shared for the same reason: the `@Contextual Instant` fields, such as
 * [DosingDecisionDataDto.GlucoseValueDto.time], must resolve to the same [InstantSerializer]
 * reading as they did writing.
 */
private val dosingDecisionJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
    explicitNulls = false
    classDiscriminator =
        "__type"  // Use different discriminator to avoid conflict with 'type' property
    serializersModule = SerializersModule {
        contextual(Instant::class, InstantSerializer)
        contextual(TimeZone::class, TimeZoneSerializer)
        // Configure BaseData polymorphism
    }
}

fun DosingDecisionDataDto.toEntity(): DosingDecisionDataEntity {
    val json = dosingDecisionJson

    return DosingDecisionDataEntity(
        id = id,
        type = json.encodeToString(type),
        time = time?.epochSeconds,
        annotations = annotations.let { json.encodeToString(it) },
        associations = associations.let { json.encodeToString(it) },
        clockDriftOffset = clockDriftOffset?.inWholeMilliseconds,
        conversionOffset = conversionOffset?.inWholeMilliseconds,
        dataSetId = dataSetId,
        deviceTime = deviceTime,
        notes = notes.let { json.encodeToString(it) },
        timeZone = timeZone?.id,
        timeZoneOffset = timeZoneOffset,
        reason = reason,
        carbsOnBoard = carbsOnBoard?.let { json.encodeToString(it) },
        insulinOnBoard = insulinOnBoard?.let { json.encodeToString(it) },
        recommendedBasal = recommendedBasal?.let { Json.encodeToString(it) },
        recommendedBolus = recommendedBolus?.let { json.encodeToString(it) },
        requestedBolus = requestedBolus?.let { json.encodeToString(it) },
        scheduleTimeZoneOffset = scheduleTimeZoneOffset,
        units = json.encodeToString(units),
        smbg = smbg?.let { json.encodeToString(it) },
        bgHistorical = bgHistorical?.let { json.encodeToString(it) },
        bgForecast = bgForecast?.let { json.encodeToString(it) },
        bgTargetSchedule = bgTargetSchedule?.let { json.encodeToString(it) },
        food = food?.let { json.encodeToString(it) },
        originalFood = originalFood?.let { json.encodeToString(it) },
        warnings = warnings?.let { json.encodeToString(it) },
        errors = errors?.let { json.encodeToString(it) },
        origin = origin?.let { json.encodeToString(it) },
        payload = payload?.let { json.encodeToString(it) },
    )
}

fun DosingDecisionDataEntity.toDto() = DosingDecisionDataDto(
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
    reason = reason,
    carbsOnBoard = carbsOnBoard?.let { Json.decodeFromString(it) },
    insulinOnBoard = insulinOnBoard?.let { Json.decodeFromString(it) },
    recommendedBasal = recommendedBasal?.let { Json.decodeFromString(it) },
    recommendedBolus = recommendedBolus?.let { Json.decodeFromString(it) },
    requestedBolus = requestedBolus?.let { Json.decodeFromString(it) },
    scheduleTimeZoneOffset = scheduleTimeZoneOffset,
    units = Json.decodeFromString(units),
    smbg = smbg
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<DosingDecisionDataDto.GlucoseValueDto>(it) },
    bgHistorical = bgHistorical
        ?.takeUnless { it == "null" }
        ?.let {
            dosingDecisionJson.decodeFromString<List<DosingDecisionDataDto.GlucoseValueDto>>(it)
        },
    bgForecast = bgForecast
        ?.takeUnless { it == "null" }
        ?.let {
            dosingDecisionJson.decodeFromString<List<DosingDecisionDataDto.GlucoseValueDto>>(it)
        },
    bgTargetSchedule = bgTargetSchedule
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<List<BloodGlucoseDto.StartTargetDto>>(it) },
    food = food
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<DosingDecisionDataDto.FoodDto>(it) },
    originalFood = originalFood
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<DosingDecisionDataDto.FoodDto>(it) },
    warnings = warnings
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<List<DosingDecisionDataDto.IssueDto>>(it) },
    errors = errors
        ?.takeUnless { it == "null" }
        ?.let { dosingDecisionJson.decodeFromString<List<DosingDecisionDataDto.IssueDto>>(it) },
    origin = origin?.takeUnless { it == "null" }?.let { Json.decodeFromString<OriginDto>(it) },
    payload = payload
        ?.takeUnless { it == "null" }
        ?.let { Json.decodeFromString<DosingDecisionDataDto.PayloadDto>(it) },
)
