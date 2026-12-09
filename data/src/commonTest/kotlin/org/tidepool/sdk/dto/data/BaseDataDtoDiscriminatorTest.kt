package org.tidepool.sdk.dto.data

import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tidepool.sdk.di.createTidepoolJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BaseDataDtoDiscriminatorTest {

    private val json = createTidepoolJson()

    // Each datum used to go up with "__type": "org.tidepool.sdk.dto.data.<X>Dto". The platform ignores
    // it and iOS sends no such key, so it was only wasted bytes and leaked Kotlin class names.
    @Test
    fun `uploaded datums carry no class discriminator, only the platform's type`() {
        // Encoded as DataApi's `@Body data: List<BaseDataDto>` is: polymorphically.
        val datums: List<BaseDataDto> = listOf(
            BasalAutomatedDataDto(
                deliveryType = BasalAutomatedDataDto.DeliveryTypeDto.Automated,
                duration = 300_000,
            ),
            BolusDataDto(deliveryContext = DeliveryContextDto.Algorithm),
            ContinuousGlucoseDataDto(),
            DosingDecisionDataDto(reason = "loop"),
            FoodDataDto(),
            InsulinDataDto(
                dose = DoseDto(InsulinDto.UnitsDto.Units, total = 1.0, food = null, correction = null, active = null),
                site = null,
            ),
            SmbgDataDto(),
            PumpStatusDataDto(),
            ControllerStatusDataDto(),
            CgmSettingsDataDto(),
            ControllerSettingsDataDto(),
            PumpSettingsDataDto(),
            DeviceEventDataDto(subType = DeviceEventDataDto.SubTypeDto.SensorStart),
        )

        json.encodeToJsonElement(datums).jsonArray.zip(datums).forEach { (element, datum) ->
            val fields = element.jsonObject
            val name = datum::class.simpleName
            assertFalse("__type" in fields, name)
            val type = json.encodeToJsonElement(datum.type).jsonPrimitive.content
            assertEquals(type, fields["type"]?.jsonPrimitive?.content, name)
        }
    }
}
