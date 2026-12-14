package org.tidepool.sdk.dto.data

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.toDomain
import org.tidepool.sdk.dto.toDto
import org.tidepool.sdk.model.data.AlertData
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Mirrors TidepoolKit's TAlertDatum. */
@Serializable
data class AlertDataDto(
    override val id: String = "",
    override val type: DataTypeDto = DataTypeDto.Alert,
    @Contextual
    override val time: Instant? = null,
    override val annotations: List<Map<String, String>>? = null,
    override val associations: List<AssociationDto> = emptyList(),
    @Contextual
    override val clockDriftOffset: Duration? = null,
    @Contextual
    override val conversionOffset: Duration? = null,
    override val dataSetId: String? = null,
    override val deviceTime: String? = null,
    override val notes: List<String> = emptyList(),
    @Contextual
    @SerialName("timezone")
    override val timeZone: TimeZone? = null,
    @Contextual
    @SerialName("timezoneOffset")
    override val timeZoneOffset: Int? = null,

    @SerialName("name")
    val name: String? = null,
    @SerialName("priority")
    val priority: PriorityDto? = null,
    @SerialName("trigger")
    val trigger: TriggerDto? = null,
    /** Whole seconds, as iOS sends it. */
    @SerialName("triggerDelay")
    val triggerDelay: Int? = null,
    @SerialName("sound")
    val sound: SoundDto? = null,
    @SerialName("soundName")
    val soundName: String? = null,
    @Contextual
    @SerialName("issuedTime")
    val issuedTime: Instant? = null,
    @Contextual
    @SerialName("acknowledgedTime")
    val acknowledgedTime: Instant? = null,
    @Contextual
    @SerialName("retractedTime")
    val retractedTime: Instant? = null,
    @SerialName("origin")
    val origin: OriginDto? = null,
    @SerialName("payload")
    val payload: PayloadDto? = null,
) : BaseDataDto() {

    @Serializable
    enum class PriorityDto {
        @SerialName("critical")
        Critical,

        @SerialName("normal")
        Normal,

        @SerialName("timeSensitive")
        TimeSensitive,
    }

    @Serializable
    enum class SoundDto {
        @SerialName("name")
        Name,

        @SerialName("silence")
        Silence,

        @SerialName("vibrate")
        Vibrate,
    }

    @Serializable
    enum class TriggerDto {
        @SerialName("delayed")
        Delayed,

        @SerialName("immediate")
        Immediate,

        @SerialName("repeating")
        Repeating,
    }

    @Serializable
    data class PayloadDto(
        @SerialName("syncIdentifier")
        val syncIdentifier: String,
        /** A flat object of primitives. */
        @SerialName("metadata")
        val metadata: JsonObject? = null,
    )
}

fun AlertDataDto.toDomain(): AlertData = AlertData(
    id = id,
    type = type.toDomain(),
    time = time,
    annotations = annotations,
    associations = associations.map { it.toDomain() },
    clockDriftOffset = clockDriftOffset,
    conversionOffset = conversionOffset,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = notes,
    timeZone = timeZone,
    timeZoneOffset = timeZoneOffset,
    name = name,
    priority = priority?.toDomain(),
    trigger = trigger?.toDomain(),
    triggerDelay = triggerDelay?.seconds,
    sound = sound?.toDomain(),
    soundName = soundName,
    issuedTime = issuedTime,
    acknowledgedTime = acknowledgedTime,
    retractedTime = retractedTime,
    origin = origin?.toDomain(),
    payload = payload?.toDomain(),
)

fun AlertData.toDto(): AlertDataDto = AlertDataDto(
    id = id,
    type = type.toDto(),
    time = time,
    annotations = annotations?.takeUnless { it.isEmpty() },
    associations = associations.map { it.toDto() },
    clockDriftOffset = clockDriftOffset,
    conversionOffset = conversionOffset,
    dataSetId = dataSetId,
    deviceTime = deviceTime,
    notes = notes,
    timeZone = timeZone,
    timeZoneOffset = timeZoneOffset,
    name = name,
    priority = priority?.toDto(),
    trigger = trigger?.toDto(),
    triggerDelay = triggerDelay?.inWholeSeconds?.toInt(),
    sound = sound?.toDto(),
    soundName = soundName,
    issuedTime = issuedTime,
    acknowledgedTime = acknowledgedTime,
    retractedTime = retractedTime,
    origin = origin?.toDto(),
    payload = payload?.toDto(),
)

fun AlertDataDto.PriorityDto.toDomain(): AlertData.Priority = when (this) {
    AlertDataDto.PriorityDto.Critical -> AlertData.Priority.Critical
    AlertDataDto.PriorityDto.Normal -> AlertData.Priority.Normal
    AlertDataDto.PriorityDto.TimeSensitive -> AlertData.Priority.TimeSensitive
}

fun AlertData.Priority.toDto(): AlertDataDto.PriorityDto = when (this) {
    AlertData.Priority.Critical -> AlertDataDto.PriorityDto.Critical
    AlertData.Priority.Normal -> AlertDataDto.PriorityDto.Normal
    AlertData.Priority.TimeSensitive -> AlertDataDto.PriorityDto.TimeSensitive
}

fun AlertDataDto.SoundDto.toDomain(): AlertData.Sound = when (this) {
    AlertDataDto.SoundDto.Name -> AlertData.Sound.Name
    AlertDataDto.SoundDto.Silence -> AlertData.Sound.Silence
    AlertDataDto.SoundDto.Vibrate -> AlertData.Sound.Vibrate
}

fun AlertData.Sound.toDto(): AlertDataDto.SoundDto = when (this) {
    AlertData.Sound.Name -> AlertDataDto.SoundDto.Name
    AlertData.Sound.Silence -> AlertDataDto.SoundDto.Silence
    AlertData.Sound.Vibrate -> AlertDataDto.SoundDto.Vibrate
}

fun AlertDataDto.TriggerDto.toDomain(): AlertData.Trigger = when (this) {
    AlertDataDto.TriggerDto.Delayed -> AlertData.Trigger.Delayed
    AlertDataDto.TriggerDto.Immediate -> AlertData.Trigger.Immediate
    AlertDataDto.TriggerDto.Repeating -> AlertData.Trigger.Repeating
}

fun AlertData.Trigger.toDto(): AlertDataDto.TriggerDto = when (this) {
    AlertData.Trigger.Delayed -> AlertDataDto.TriggerDto.Delayed
    AlertData.Trigger.Immediate -> AlertDataDto.TriggerDto.Immediate
    AlertData.Trigger.Repeating -> AlertDataDto.TriggerDto.Repeating
}

private fun AlertDataDto.PayloadDto.toDomain() = AlertData.Payload(
    syncIdentifier = syncIdentifier,
    metadata = metadata?.toMetadataMap(),
)

private fun AlertData.Payload.toDto() = AlertDataDto.PayloadDto(
    syncIdentifier = syncIdentifier,
    metadata = metadata?.toJsonObject(),
)

/** Long, Double and Boolean keep their JSON type; anything else is sent as its text. */
private fun Map<String, Any>.toJsonObject() = JsonObject(mapValues { (_, value) -> value.toJsonPrimitive() })

private fun Any.toJsonPrimitive(): JsonPrimitive = when (this) {
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    else -> JsonPrimitive(toString())
}

/** The inverse of [toJsonObject]: a null or a nested object or array has no primitive to read, so it is dropped. */
private fun JsonObject.toMetadataMap(): Map<String, Any> =
    entries.mapNotNull { (key, element) -> element.toMetadataValue()?.let { key to it } }.toMap()

private fun JsonElement.toMetadataValue(): Any? {
    if (this !is JsonPrimitive || this is JsonNull) return null
    if (isString) return content
    return booleanOrNull ?: longOrNull ?: doubleOrNull
}
