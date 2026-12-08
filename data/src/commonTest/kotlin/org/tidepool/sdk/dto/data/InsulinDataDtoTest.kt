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

/**
 * [InsulinDataDto]'s formulation is keyed `formulation`, matching TidepoolKit's
 * `TInsulinDatum`, unlike bolus and automated basal, which both use `insulinFormulation`.
 */
class InsulinDataDtoTest {

    private val json = createTidepoolJson()

    @Test
    fun `formulation encodes under the key formulation, not insulinFormulation`() {
        val datum = InsulinDataDto(
            dose = dose,
            site = null,
            formulation = InsulinFormulationDto(
                simple = InsulinFormulationDto.SimpleDto(
                    actingType = InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid,
                    brand = "NovoLog",
                ),
            ),
        )

        val encoded = json.encodeToJsonElement(datum).jsonObject
        assertFalse("insulinFormulation" in encoded)
        val formulation = encoded.getValue("formulation").jsonObject
        assertEquals("NovoLog", formulation.getValue("simple").jsonObject.getValue("brand").jsonPrimitive.content)
    }

    @Test
    fun `payload duration is sent as milliseconds`() {
        val datum = InsulinDataDto(
            dose = dose,
            site = null,
            payload = InsulinDataDto.PayloadDto(syncIdentifier = "sync-1", duration = 600_000L),
        )

        val encoded = json.encodeToJsonElement(datum).jsonObject.getValue("payload").jsonObject
        assertEquals("600000", encoded.getValue("duration").jsonPrimitive.content)
    }

    @Test
    fun `formulation and payload round-trip through the outbox entity`() {
        val datum = InsulinDataDto(
            dose = dose,
            site = null,
            formulation = InsulinFormulationDto(
                simple = InsulinFormulationDto.SimpleDto(
                    actingType = InsulinFormulationDto.SimpleDto.ActingTypeDto.Rapid,
                    brand = "NovoLog",
                ),
            ),
            payload = InsulinDataDto.PayloadDto(syncIdentifier = "sync-1", duration = 600_000L),
        )

        val read = datum.toEntity().toDto()

        assertEquals("NovoLog", read.formulation?.simple?.brand)
        assertEquals("sync-1", read.payload?.syncIdentifier)
        assertEquals(600_000L, read.payload?.duration)
    }

    @Test
    fun `a null formulation and payload are both omitted`() {
        val datum = InsulinDataDto(dose = dose, site = null)

        val encoded = json.encodeToJsonElement(datum).jsonObject
        assertFalse("formulation" in encoded)
        assertFalse("payload" in encoded)
    }

    private val dose = DoseDto(units = InsulinDto.UnitsDto.Units, total = 1.0, food = null, correction = null, active = null)
}
