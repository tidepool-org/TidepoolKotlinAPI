package org.tidepool.sdk.model.data

import org.tidepool.sdk.model.Association
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration

/** An alert the app issued, and when it was acknowledged or retracted. Mirrors TidepoolKit's TAlertDatum. */
data class AlertData(
    override val id: String,
    override val type: DataType = DataType.Alert,
    override val time: Instant? = null,
    override val annotations: List<Map<String, String>>? = null,
    override val associations: List<Association> = emptyList(),
    override val clockDriftOffset: Duration? = null,
    override val conversionOffset: Duration? = null,
    override val dataSetId: String? = null,
    override val deviceTime: String? = null,
    override val notes: List<String> = emptyList(),
    override val timeZone: TimeZone? = null,
    override val timeZoneOffset: Int? = null,
    val name: String? = null,
    val priority: Priority? = null,
    val trigger: Trigger? = null,
    val triggerDelay: Duration? = null,
    val sound: Sound? = null,
    val soundName: String? = null,
    val issuedTime: Instant? = null,
    val acknowledgedTime: Instant? = null,
    val retractedTime: Instant? = null,
    /**
     * Where the alert came from. Uploading a datum with the same origin id replaces the earlier
     * one (the data set deduplicates by origin), and a queued deletion selects it by that id.
     */
    val origin: Origin? = null,
    val payload: Payload? = null,
) : BaseData(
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
) {

    enum class Priority {
        Critical,
        Normal,
        TimeSensitive,
    }

    enum class Sound {
        Name,
        Silence,
        Vibrate,
    }

    enum class Trigger {
        Delayed,
        Immediate,
        Repeating,
    }

    /** [metadata] values are String, Long, Double or Boolean, as the alert recorded them. */
    data class Payload(
        val syncIdentifier: String,
        val metadata: Map<String, Any>? = null,
    )
}
