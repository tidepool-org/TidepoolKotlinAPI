package org.tidepool.sdk.model.data

import org.tidepool.sdk.model.Association
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration

// schema insulin.v1
data class InsulinData(
    override val id: String,
    override val type: DataType = DataType.Insulin,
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
    val dose: Dose,
    val site: String?,
    /**
     * Where the dose came from. Uploading a datum with the same origin id replaces the earlier
     * one, and a deletion selects it by that id (the data set deduplicates by origin).
     */
    val origin: Origin? = null,
    val formulation: InsulinFormulation? = null,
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

    data class Payload(
        val syncIdentifier: String,
        /** Milliseconds. */
        val duration: Long? = null,
    )
}