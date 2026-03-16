package eu.exerlog.app.util

import kotlin.math.roundToInt

object WeightUtils {

    private const val KG_TO_LBS = 2.20462

    fun kgToLbs(kg: Double): Double = kg * KG_TO_LBS

    fun lbsToKg(lbs: Double): Double = lbs / KG_TO_LBS

    /**
     * Formats weight according to the user's unit preference.
     * @param kg weight in kilograms
     * @param unitPref "metric" or "imperial"
     * @return formatted string, e.g. "100.0 kg" or "220.5 lbs"
     */
    fun formatWeight(kg: Double, unitPref: String): String {
        return if (unitPref == "imperial") {
            val lbs = kgToLbs(kg)
            val rounded = (lbs * 10).roundToInt() / 10.0
            "$rounded lbs"
        } else {
            val rounded = (kg * 10).roundToInt() / 10.0
            "$rounded kg"
        }
    }
}
