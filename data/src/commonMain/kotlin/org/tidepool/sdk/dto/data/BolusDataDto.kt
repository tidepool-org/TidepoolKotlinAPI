package org.tidepool.sdk.dto.data

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.tidepool.sdk.dto.AssociationDto
import org.tidepool.sdk.dto.toDomain
import org.tidepool.sdk.dto.toDto
import org.tidepool.sdk.model.data.BolusData
import org.tidepool.sdk.model.data.BolusSubtype
import org.tidepool.sdk.model.data.DeliveryContext
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration

// schema bolus.v1
// line 2330
@Serializable
data class BolusDataDto(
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
    
    @SerialName("subType")
    val subType: BolusSubtypeDto = BolusSubtypeDto.Normal,
    @SerialName("deliveryContext")
    val deliveryContext: DeliveryContextDto? = null,
    @SerialName("normal")
    val normal: Double? = null,
    @SerialName("expectedNormal")
    val expectedNormal: Double? = null,
    @SerialName("origin")
    val origin: OriginDto? = null,
    @SerialName("insulinFormulation")
    val insulinFormulation: InsulinFormulationDto? = null,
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

@Serializable
enum class BolusSubtypeDto {
    @SerialName("automated")
    Automated,
    @SerialName("dual/square")
    DualSquare,
    @SerialName("normal")
    Normal,
    @SerialName("square")
    Square,
    ;
}

@Serializable
enum class DeliveryContextDto {
    
    @SerialName("device")
    Device,
    
    @SerialName("algorithm")
    Algorithm,
    
    @SerialName("remote")
    Remote,
    
    @SerialName("undetermined")
    Undetermined,
    ;
}

fun BolusDataDto.toDomain(): BolusData = BolusData(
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
    subType = subType.toDomain(),
    deliveryContext = deliveryContext?.toDomain(),
    normal = normal,
    expectedNormal = expectedNormal,
    origin = origin?.toDomain(),
    insulinFormulation = insulinFormulation?.toDomain(),
    payload = payload?.toDomain(),
)

private fun BolusDataDto.PayloadDto.toDomain() = BolusData.Payload(
    syncIdentifier = syncIdentifier,
    duration = duration,
)

private fun BolusData.Payload.toDto() = BolusDataDto.PayloadDto(
    syncIdentifier = syncIdentifier,
    duration = duration,
)

fun DeliveryContextDto.toDomain(): DeliveryContext = when (this) {
    DeliveryContextDto.Device -> DeliveryContext.Device
    DeliveryContextDto.Algorithm -> DeliveryContext.Algorithm
    DeliveryContextDto.Remote -> DeliveryContext.Remote
    DeliveryContextDto.Undetermined -> DeliveryContext.Undetermined
}

fun BolusSubtypeDto.toDomain(): BolusSubtype = when (this) {
    BolusSubtypeDto.Automated -> BolusSubtype.Automated
    BolusSubtypeDto.DualSquare -> BolusSubtype.DualSquare
    BolusSubtypeDto.Normal -> BolusSubtype.Normal
    BolusSubtypeDto.Square -> BolusSubtype.Square
}

fun BolusData.toDto(): BolusDataDto = BolusDataDto(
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
    subType = subType.toDto(),
    deliveryContext = deliveryContext?.toDto(),
    normal = normal,
    expectedNormal = expectedNormal,
    origin = origin?.toDto(),
    insulinFormulation = insulinFormulation?.toDto(),
    payload = payload?.toDto(),
)

fun DeliveryContext.toDto(): DeliveryContextDto = when (this) {
    DeliveryContext.Device -> DeliveryContextDto.Device
    DeliveryContext.Algorithm -> DeliveryContextDto.Algorithm
    DeliveryContext.Remote -> DeliveryContextDto.Remote
    DeliveryContext.Undetermined -> DeliveryContextDto.Undetermined
}

fun BolusSubtype.toDto(): BolusSubtypeDto = when (this) {
    BolusSubtype.Automated -> BolusSubtypeDto.Automated
    BolusSubtype.DualSquare -> BolusSubtypeDto.DualSquare
    BolusSubtype.Normal -> BolusSubtypeDto.Normal
    BolusSubtype.Square -> BolusSubtypeDto.Square
}