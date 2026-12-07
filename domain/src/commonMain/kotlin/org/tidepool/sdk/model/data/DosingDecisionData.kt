package org.tidepool.sdk.model.data

import org.tidepool.sdk.model.Association
import kotlin.time.Instant
import java.util.TimeZone
import kotlin.time.Duration

// TODO: finish implementing dosingdecision.v1
data class DosingDecisionData(
    override val id: String,
    override val type: DataType = DataType.DosingDecision,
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
    val reason: String,
    val carbsOnBoard: CarbsOnBoard? = null,
    val insulinOnBoard: InsulinOnBoard? = null,
    val recommendedBasal: RecommendedBasal? = null,
    val recommendedBolus: RecommendedBolus? = null,
    val requestedBolus: RequestedBolus? = null,
    val scheduleTimeZoneOffset: Int? = null,
    val units: Units = Units(),
    val smbg: BloodGlucose? = null,
    val bgHistorical: List<BloodGlucose>? = null,
    val bgForecast: List<BloodGlucose>? = null,
    val bgTargetSchedule: List<org.tidepool.sdk.model.BloodGlucose.StartTarget>? = null,
    val food: Food? = null,
    val originalFood: Food? = null,
    val warnings: List<Issue>? = null,
    val errors: List<Issue>? = null,
    /**
     * Where the decision came from. Uploading a datum with the same origin id replaces the
     * earlier one (the data set deduplicates by origin), and a queued deletion selects it by
     * that id.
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

    /**
     * `smbg`/`bgHistorical`/`bgForecast`'s shape, matching iOS's `{time, value}` rather than
     * [org.tidepool.sdk.model.BloodGlucose.GlucoseReading]'s `{amount, units, time}`: the unit is
     * declared once, in [Units.bg], not per reading.
     */
    data class BloodGlucose(
        val time: Instant? = null,
        val value: Double,
    )

    /** `food`/`originalFood`'s shape: schema `food.v1`'s subset `TDosingDecisionDatum` sends. */
    data class Food(
        val time: Instant? = null,
        val nutrition: FoodData.Nutrition? = null,
    )

    /** `warnings`/`errors`' shape: schema `issue.v1`. */
    data class Issue(
        val id: String,
        val metadata: Map<String, String>? = null,
    )

    data class CarbsOnBoard(
        val time: Instant? = null,
        val amount: Double = -1.0,
    )
    
    data class InsulinOnBoard(
        val time: Instant? = null,
        val amount: Double = -1.0,
    )
    
    data class RecommendedBasal(
        val rate: Double = -1.0,
        /** Milliseconds. Sent to the platform as an integer number of milliseconds. */
        val duration: Double? = null,
    )
    
    data class RecommendedBolus(
        val amount: Double = -1.0,
    )
    
    data class RequestedBolus(
        val amount: Double = -1.0,
    )
    
    data class Units(
        val bg: org.tidepool.sdk.model.BloodGlucose.Units =
            org.tidepool.sdk.model.BloodGlucose.Units.MilligramsPerDeciliter,
        val carb: Carb = Carb.Exchanges,
        val insulin: Insulin = Insulin.Units,
    ) {
        
        enum class Carb {
            Exchanges,
            Grams,
            ;
        }
        
        enum class Insulin {
            Units,
        }
    }

    data class Payload(
        val syncIdentifier: String,
        val syncVersion: Int? = null,
    )
}