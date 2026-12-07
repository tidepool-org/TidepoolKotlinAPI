package org.tidepool.sdk.dto.data

import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tidepool.sdk.database.entity.data.toDto
import org.tidepool.sdk.database.entity.data.toEntity
import org.tidepool.sdk.di.createTidepoolJson
import org.tidepool.sdk.model.data.DosingDecisionData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Instant

/**
 * [DosingDecisionData.RecommendedBasal.duration] is milliseconds, kept as a `Double` on the
 * domain side for arithmetic, but TidepoolKit's `TDosingDecisionDatum` sends it as an integer
 * (`Int(duration.milliseconds)`), not a floating point number of minutes.
 */
class DosingDecisionDataDtoTest {

    private val json = createTidepoolJson()

    @Test
    fun `smbg sends only time and value, not amount or units`() {
        val decision = DosingDecisionDataDto(
            reason = "loop",
            smbg = DosingDecisionDataDto.GlucoseValueDto(
                time = Instant.fromEpochSeconds(100),
                value = 120.0,
            ),
        )

        val encoded = json.encodeToJsonElement(decision).jsonObject.getValue("smbg").jsonObject

        assertEquals("120.0", encoded.getValue("value").jsonPrimitive.content)
        assertFalse("amount" in encoded)
        assertFalse("units" in encoded)
    }

    @Test
    fun `bgTargetSchedule sends an integer millisecond start`() {
        val decision = DosingDecisionDataDto(
            reason = "loop",
            bgTargetSchedule = listOf(
                org.tidepool.sdk.dto.BloodGlucoseDto.StartTargetDto(
                    start = 0L,
                    target = null,
                    range = null,
                    low = 80.0,
                    high = 120.0,
                ),
            ),
        )

        val encoded = json.encodeToJsonElement(decision).jsonObject
            .getValue("bgTargetSchedule").jsonArray.single().jsonObject

        assertEquals("0", encoded.getValue("start").jsonPrimitive.content)
        assertEquals("80.0", encoded.getValue("low").jsonPrimitive.content)
        assertEquals("120.0", encoded.getValue("high").jsonPrimitive.content)
    }

    @Test
    fun `food sends the nutrition shape`() {
        val decision = DosingDecisionDataDto(
            reason = "loop",
            food = DosingDecisionDataDto.FoodDto(
                time = Instant.fromEpochSeconds(100),
                nutrition = FoodDataDto.NutritionDto(
                    carbohydrate = FoodDataDto.CarbohydrateDto(net = 30.0, units = NutrientUnitDto.Grams),
                    estimatedAbsorptionDuration = 10_800,
                ),
            ),
        )

        val encoded = json.encodeToJsonElement(decision).jsonObject.getValue("food").jsonObject
        val nutrition = encoded.getValue("nutrition").jsonObject

        assertEquals("30.0", nutrition.getValue("carbohydrate").jsonObject.getValue("net").jsonPrimitive.content)
        assertEquals("10800", nutrition.getValue("estimatedAbsorptionDuration").jsonPrimitive.content)
    }

    @Test
    fun `warnings and errors drop an empty metadata map`() {
        // The dropping happens in DosingDecisionData.Issue.toDto(), not the Dto class itself.
        val decision = DosingDecisionData(
            id = "id",
            reason = "loop",
            warnings = listOf(DosingDecisionData.Issue(id = "pumpStatusStale", metadata = emptyMap())),
            errors = listOf(DosingDecisionData.Issue(id = "alert", metadata = mapOf("key" to "value"))),
        ).toDto()

        val encodedWarning = json.encodeToJsonElement(decision).jsonObject
            .getValue("warnings").jsonArray.single().jsonObject
        val encodedError = json.encodeToJsonElement(decision).jsonObject
            .getValue("errors").jsonArray.single().jsonObject

        assertFalse("metadata" in encodedWarning)
        assertEquals("value", encodedError.getValue("metadata").jsonObject.getValue("key").jsonPrimitive.content)
    }

    @Test
    fun `null or empty new fields are all omitted`() {
        val decision = DosingDecisionDataDto(reason = "loop")

        val encoded = json.encodeToJsonElement(decision).jsonObject

        assertFalse("smbg" in encoded)
        assertFalse("bgHistorical" in encoded)
        assertFalse("bgForecast" in encoded)
        assertFalse("bgTargetSchedule" in encoded)
        assertFalse("food" in encoded)
        assertFalse("originalFood" in encoded)
        assertFalse("warnings" in encoded)
        assertFalse("errors" in encoded)
    }

    /**
     * Every `time` here is set on purpose: production always sets them, and they are the only
     * `@Contextual Instant` fields in these columns, so omitting them would leave the contextual
     * path through the entity's `Json` untested.
     */
    @Test
    fun `the eight new dosing decision fields round-trip through the outbox entity`() {
        val smbgTime = Instant.fromEpochSeconds(100)
        val historicalTime = Instant.fromEpochSeconds(200)
        val forecastTime = Instant.fromEpochSeconds(300)
        val foodTime = Instant.fromEpochSeconds(400)
        val originalFoodTime = Instant.fromEpochSeconds(500)
        val decision = DosingDecisionDataDto(
            reason = "loop",
            smbg = DosingDecisionDataDto.GlucoseValueDto(time = smbgTime, value = 100.0),
            bgHistorical = listOf(
                DosingDecisionDataDto.GlucoseValueDto(time = historicalTime, value = 95.0),
            ),
            bgForecast = listOf(
                DosingDecisionDataDto.GlucoseValueDto(time = forecastTime, value = 110.0),
            ),
            bgTargetSchedule = listOf(
                org.tidepool.sdk.dto.BloodGlucoseDto.StartTargetDto(
                    start = 0L,
                    target = null,
                    range = null,
                    low = 80.0,
                    high = 120.0,
                ),
            ),
            food = DosingDecisionDataDto.FoodDto(
                time = foodTime,
                nutrition = FoodDataDto.NutritionDto(carbohydrate = FoodDataDto.CarbohydrateDto(net = 30.0)),
            ),
            originalFood = DosingDecisionDataDto.FoodDto(
                time = originalFoodTime,
                nutrition = FoodDataDto.NutritionDto(carbohydrate = FoodDataDto.CarbohydrateDto(net = 45.0)),
            ),
            warnings = listOf(DosingDecisionDataDto.IssueDto(id = "pumpStatusStale")),
            errors = listOf(DosingDecisionDataDto.IssueDto(id = "alert", metadata = mapOf("key" to "value"))),
        )

        val read = decision.toEntity().toDto()

        assertEquals(100.0, read.smbg?.value)
        assertEquals(smbgTime, read.smbg?.time)
        assertEquals(listOf(95.0), read.bgHistorical?.map { it.value })
        assertEquals(listOf(historicalTime), read.bgHistorical?.map { it.time })
        assertEquals(listOf(110.0), read.bgForecast?.map { it.value })
        assertEquals(listOf(forecastTime), read.bgForecast?.map { it.time })
        assertEquals(80.0, read.bgTargetSchedule?.single()?.low)
        assertEquals(30.0, read.food?.nutrition?.carbohydrate?.net)
        assertEquals(foodTime, read.food?.time)
        assertEquals(45.0, read.originalFood?.nutrition?.carbohydrate?.net)
        assertEquals(originalFoodTime, read.originalFood?.time)
        assertEquals("pumpStatusStale", read.warnings?.single()?.id)
        assertEquals("value", read.errors?.single()?.metadata?.get("key"))
    }

    @Test
    fun `an outbox row from before version 6 decodes with the new fields null`() {
        val decision = DosingDecisionDataDto(reason = "loop")

        val read = decision.toEntity().toDto()

        assertNull(read.smbg)
        assertNull(read.bgHistorical)
        assertNull(read.bgForecast)
        assertNull(read.bgTargetSchedule)
        assertNull(read.food)
        assertNull(read.originalFood)
        assertNull(read.warnings)
        assertNull(read.errors)
    }

    @Test
    fun `recommendedBasal duration is sent as an integer number of milliseconds`() {
        val decision = DosingDecisionDataDto(
            reason = "loop",
            recommendedBasal = DosingDecisionDataDto.RecommendedBasalDto(rate = 0.5, duration = 1_800_123L),
        )

        val encoded = json.encodeToJsonElement(decision).jsonObject
            .getValue("recommendedBasal").jsonObject
            .getValue("duration")

        assertEquals("1800123", encoded.jsonPrimitive.content)
    }

    @Test
    fun `recommendedBasal duration round-trips through the domain model as a Double`() {
        val dto = DosingDecisionDataDto.RecommendedBasalDto(rate = 0.5, duration = 1_800_000L)

        val domain = dto.toDomain()
        assertEquals(1_800_000.0, domain.duration)

        val roundTripped = domain.toDto()
        assertEquals(1_800_000L, roundTripped.duration)
    }

    @Test
    fun `a fractional millisecond duration rounds to the nearest integer`() {
        val domain = DosingDecisionData.RecommendedBasal(rate = 0.5, duration = 1_800_000.6)

        assertEquals(1_800_001L, domain.toDto().duration)
    }
}
