package org.tidepool.sdk.model.data

/**
 * TidepoolKit's TInsulinDatum.Formulation, in the simple form iOS sends for a dose's insulin
 * type: an acting type and a brand. TidepoolKit's compounds and concentration aren't modelled.
 *
 * Top-level (not nested in [PumpSettingsData]) since bolus, insulin and automated basal datums
 * carry one too.
 */
data class InsulinFormulation(
    val name: String? = null,
    val simple: Simple? = null,
) {
    data class Simple(
        val actingType: ActingType? = null,
        val brand: String? = null,
    ) {
        enum class ActingType {
            Rapid,
            Short,
            Intermediate,
            Long,
        }
    }
}
