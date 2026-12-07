package org.tidepool.sdk.dto.data

import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.toDomain
import org.tidepool.sdk.dto.toDto
import org.tidepool.sdk.model.data.InsulinData
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration

// schema insulin.v1
@Serializable
data class InsulinDataDto(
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
    
    @SerialName("dose")
    val dose: DoseDto,
    @SerialName("site")
    val site: String?,
    @SerialName("origin")
    val origin: OriginDto? = null,
    @SerialName("formulation")
    val formulation: InsulinFormulationDto? = null,
    @SerialName("payload")
    val payload: PayloadDto? = null,
) : BaseDataDto() {

    @Serializable
    data class PayloadDto(
        @SerialName("syncIdentifier")
        val syncIdentifier: String,
        /** Milliseconds. */
        @SerialName("duration")
        val duration: Long? = null,
    )
}

fun InsulinDataDto.toDomain(): InsulinData = InsulinData(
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
    dose = dose.toDomain(),
    site = site,
    origin = origin?.toDomain(),
    formulation = formulation?.toDomain(),
    payload = payload?.toDomain(),
)

private fun InsulinDataDto.PayloadDto.toDomain() = InsulinData.Payload(
    syncIdentifier = syncIdentifier,
    duration = duration,
)

private fun InsulinData.Payload.toDto() = InsulinDataDto.PayloadDto(
    syncIdentifier = syncIdentifier,
    duration = duration,
)

fun InsulinData.toDto(): InsulinDataDto = InsulinDataDto(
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
    dose = dose.toDto(),
    site = site,
    origin = origin?.toDto(),
    formulation = formulation?.toDto(),
    payload = payload?.toDto(),
)
