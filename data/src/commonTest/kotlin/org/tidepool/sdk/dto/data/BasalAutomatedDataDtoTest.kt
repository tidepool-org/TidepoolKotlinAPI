package org.tidepool.sdk.dto.data

import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tidepool.sdk.database.entity.data.toDto
import org.tidepool.sdk.database.entity.data.toEntity
import org.tidepool.sdk.di.createTidepoolJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BasalAutomatedDataDtoTest {

    private val json = createTidepoolJson()

    @Test
    fun `insulinFormulation encodes as TidepoolKit's formulation object`() {
        val datum = BasalAutomatedDataDto(
            deliveryType = BasalAutomatedDataDto.DeliveryTypeDto.Scheduled,
            duration = 1_800_000L,
            insulinFormulation = InsulinFormulationDto(
                simple = InsulinFormulationDto.SimpleDto(
                    actingType = InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid,
                    brand = "NovoLog",
                ),
            ),
        )

        val encoded = json.encodeToJsonElement(datum).jsonObject.getValue("insulinFormulation").jsonObject
        assertEquals("NovoLog", encoded.getValue("simple").jsonObject.getValue("brand").jsonPrimitive.content)
    }

    @Test
    fun `insulinFormulation round-trips through the outbox entity`() {
        val datum = BasalAutomatedDataDto(
            deliveryType = BasalAutomatedDataDto.DeliveryTypeDto.Automated,
            duration = 1_800_000L,
            insulinFormulation = InsulinFormulationDto(
                simple = InsulinFormulationDto.SimpleDto(
                    actingType = InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid,
                    brand = "NovoLog",
                ),
            ),
        )

        val read = datum.toEntity().toDto()

        assertEquals("NovoLog", read.insulinFormulation?.simple?.brand)
    }

    @Test
    fun `a null insulinFormulation is omitted`() {
        val datum = BasalAutomatedDataDto(
            deliveryType = BasalAutomatedDataDto.DeliveryTypeDto.Suspend,
            duration = 0L,
        )

        val encoded = json.encodeToJsonElement(datum).jsonObject
        assertFalse("insulinFormulation" in encoded)
    }
}
