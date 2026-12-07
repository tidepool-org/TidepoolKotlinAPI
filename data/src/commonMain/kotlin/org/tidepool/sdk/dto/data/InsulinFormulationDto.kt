package org.tidepool.sdk.dto.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.tidepool.sdk.model.data.InsulinFormulation

/**
 * TidepoolKit's `TInsulinDatum.Formulation`: `{"simple": {"actingType": "rapid", "brand": "Fiasp"}}`.
 * Top-level (not nested in [PumpSettingsDataDto]) since bolus, insulin and automated basal datums
 * carry one too.
 */
@Serializable
data class InsulinFormulationDto(
    @SerialName("name")
    val name: String? = null,
    @SerialName("simple")
    val simple: SimpleDto? = null,
) {
    @Serializable
    data class SimpleDto(
        @SerialName("actingType")
        val actingType: ActingTypeDto? = null,
        @SerialName("brand")
        val brand: String? = null,
    ) {
        @Serializable
        enum class ActingTypeDto {
            @SerialName("rapid")
            Rapid,

            @SerialName("short")
            Short,

            @SerialName("intermediate")
            Intermediate,

            @SerialName("long")
            Long,
        }
    }
}

fun InsulinFormulationDto.SimpleDto.ActingTypeDto.toDomain(): InsulinFormulation.Simple.ActingType = when (this) {
    InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid -> InsulinFormulation.Simple.ActingType.Rapid
    InsulinFormulationDto.SimpleDto.ActingTypeDto.Short -> InsulinFormulation.Simple.ActingType.Short
    InsulinFormulationDto.SimpleDto.ActingTypeDto.Intermediate -> InsulinFormulation.Simple.ActingType.Intermediate
    InsulinFormulationDto.SimpleDto.ActingTypeDto.Long -> InsulinFormulation.Simple.ActingType.Long
}

fun InsulinFormulation.Simple.ActingType.toDto(): InsulinFormulationDto.SimpleDto.ActingTypeDto = when (this) {
    InsulinFormulation.Simple.ActingType.Rapid -> InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid
    InsulinFormulation.Simple.ActingType.Short -> InsulinFormulationDto.SimpleDto.ActingTypeDto.Short
    InsulinFormulation.Simple.ActingType.Intermediate -> InsulinFormulationDto.SimpleDto.ActingTypeDto.Intermediate
    InsulinFormulation.Simple.ActingType.Long -> InsulinFormulationDto.SimpleDto.ActingTypeDto.Long
}

fun InsulinFormulationDto.toDomain(): InsulinFormulation = InsulinFormulation(
    name = name,
    simple = simple?.let { simple ->
        InsulinFormulation.Simple(
            actingType = simple.actingType?.toDomain(),
            brand = simple.brand,
        )
    },
)

fun InsulinFormulation.toDto(): InsulinFormulationDto = InsulinFormulationDto(
    name = name,
    simple = simple?.let { simple ->
        InsulinFormulationDto.SimpleDto(
            actingType = simple.actingType?.toDto(),
            brand = simple.brand,
        )
    },
)
