package com.monchito007.mweather.domain.model

/** Rain expected soon at [locationName] (blank if unknown). [time] is the place's local time. */
data class RainAlert(
    val locationName: String,
    val time: String,
    val probability: Int,
    val millimetres: Double
)

private const val HOURS_AHEAD = 3
private const val MIN_PROBABILITY = 50
private const val MIN_MILLIMETRES = 0.2

/**
 * The first rainy hour among the next [HOURS_AHEAD], or null if it stays dry or it is already
 * raining (no point in announcing it then). Snow doesn't count.
 */
fun Weather.upcomingRain(): RainAlert? {
    if ((current.precipitation ?: 0.0) > 0.0) return null
    // The first entry is the hour in progress.
    return hourly.drop(1).take(HOURS_AHEAD).firstNotNullOfOrNull { hour ->
        val probability = hour.precipitationProbability ?: 0
        val millimetres = hour.precipitation ?: 0.0
        val isSnow = (hour.snowfall ?: 0.0) > 0.0
        if (probability >= MIN_PROBABILITY && millimetres >= MIN_MILLIMETRES && !isSnow) {
            RainAlert(locationName, hour.time, probability, millimetres)
        } else {
            null
        }
    }
}
