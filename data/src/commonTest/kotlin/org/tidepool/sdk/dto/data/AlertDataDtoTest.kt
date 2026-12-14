package org.tidepool.sdk.dto.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tidepool.sdk.database.entity.data.toDto
import org.tidepool.sdk.database.entity.data.toEntity
import org.tidepool.sdk.di.createTidepoolJson
import org.tidepool.sdk.model.data.AlertData
import org.tidepool.sdk.model.data.Origin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * [AlertDataDto] reproduces the datum in TidepoolServiceKit's `SyncAlertObjectTests`, so an alert
 * goes up exactly as iOS sends it. One difference: the SDK writes whole-second times as
 * `2020-01-02T03:01:23Z`, where iOS writes `2020-01-02T03:01:23.000Z`; the platform reads both.
 */
class AlertDataDtoTest {

    private val json = createTidepoolJson()

    private val syncIdentifier = "2A67A303-1234-4CB8-8263-79498265368E"

    private val alert = AlertData(
        id = "332e6adc6287f638138b8d186dd5bd41",
        time = Instant.parse("2020-01-02T03:01:23Z"),
        name = "ManagerId.AlertId",
        priority = AlertData.Priority.TimeSensitive,
        trigger = AlertData.Trigger.Repeating,
        triggerDelay = 30.minutes,
        sound = AlertData.Sound.Name,
        soundName = "Sound Name",
        issuedTime = Instant.parse("2020-01-02T03:01:23Z"),
        acknowledgedTime = Instant.parse("2020-01-02T03:05:34Z"),
        retractedTime = Instant.parse("2020-01-02T03:06:45Z"),
        origin = Origin(id = syncIdentifier, name = "Loop", type = "application", version = "1.2.3"),
        payload = AlertData.Payload(syncIdentifier = syncIdentifier, metadata = mapOf("one" to 1L)),
    )

    private val expected = """
        {
          "acknowledgedTime": "2020-01-02T03:05:34Z",
          "id": "332e6adc6287f638138b8d186dd5bd41",
          "issuedTime": "2020-01-02T03:01:23Z",
          "name": "ManagerId.AlertId",
          "origin": {"id": "$syncIdentifier", "name": "Loop", "type": "application", "version": "1.2.3"},
          "payload": {"metadata": {"one": 1}, "syncIdentifier": "$syncIdentifier"},
          "priority": "timeSensitive",
          "retractedTime": "2020-01-02T03:06:45Z",
          "sound": "name",
          "soundName": "Sound Name",
          "time": "2020-01-02T03:01:23Z",
          "trigger": "repeating",
          "triggerDelay": 1800,
          "type": "alert"
        }
    """.trimIndent()

    @Test
    fun `an alert encodes the keys and values iOS sends`() {
        val encoded = encode(alert.toDto())

        // associations and notes are empty lists every datum sends; iOS's fixture has none to send.
        val fields = JsonObject(encoded - setOf("associations", "notes"))
        assertEquals(Json.parseToJsonElement(expected), fields, encoded.toString())
        assertEquals(Json.parseToJsonElement(expected).jsonObject.keys, fields.keys)
    }

    @Test
    fun `an alert decodes back to the datum it was encoded from`() {
        val decoded = json.decodeFromString<AlertDataDto>(expected)

        assertEquals(alert, decoded.toDomain())
        assertEquals(alert.toDto(), decoded)
    }

    @Test
    fun `an alert round-trips through the outbox entity`() {
        val entity = alert.toDto().toEntity()

        assertEquals(alert, entity.toDto().toDomain())
    }

    @Test
    fun `the outbox keeps an alert's issue, acknowledgement and retraction times to the millisecond`() {
        val precise = alert.copy(
            issuedTime = Instant.parse("2020-01-02T03:01:23.123Z"),
            acknowledgedTime = Instant.parse("2020-01-02T03:05:34.456Z"),
            retractedTime = Instant.parse("2020-01-02T03:06:45.789Z"),
        )

        val read = precise.toDto().toEntity().toDto()

        assertEquals(precise.issuedTime, read.issuedTime)
        assertEquals(precise.acknowledgedTime, read.acknowledgedTime)
        assertEquals(precise.retractedTime, read.retractedTime)
        assertEquals("2020-01-02T03:05:34.456Z", encode(read).getValue("acknowledgedTime").jsonPrimitive.content)
    }

    @Test
    fun `absent fields stay out of the upload and metadata keeps its types`() {
        val bare = AlertData(
            id = "alert-1",
            payload = AlertData.Payload(
                syncIdentifier = "sync-1",
                metadata = mapOf("count" to 2L, "ratio" to 0.5, "urgent" to true, "label" to "low"),
            ),
        )

        val encoded = encode(bare.toDto())

        assertEquals(
            setOf("id", "type", "payload", "associations", "notes"),
            encoded.keys,
        )
        val payload = encoded.getValue("payload").jsonObject
        assertEquals(
            Json.parseToJsonElement("""{"count":2,"ratio":0.5,"urgent":true,"label":"low"}"""),
            payload.getValue("metadata"),
        )
        assertEquals(bare, json.decodeFromString<AlertDataDto>(encoded.toString()).toDomain())
        assertFalse("metadata" in encode(bare.copy(payload = AlertData.Payload("sync-1")).toDto())
            .getValue("payload").jsonObject)
    }

    // Encoded as DataApi's `@Body data: List<BaseDataDto>` is: polymorphically, so the type key is the datum's.
    private fun encode(dto: AlertDataDto): JsonObject =
        json.encodeToJsonElement<BaseDataDto>(dto).jsonObject
}
