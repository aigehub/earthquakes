package com.example.earthquakes.ui.list

import com.example.earthquakes.domain.model.Earthquake

/**
 * Pure function — applies a filter to a list of earthquakes.
 * Kept side-effect free so it's trivially unit-testable.
 */
object EarthquakeFilterEngine {

    fun apply(
        earthquakes: List<Earthquake>,
        filter: EarthquakeFilter,
        now: Long,
    ): List<Earthquake> {
        val cutoff = if (filter.timeWindow.days > 0) {
            now - filter.timeWindow.days * 24L * 60L * 60L * 1000L
        } else {
            0L
        }
        val magMin = filter.magnitude.min
        val magMax = filter.magnitude.max
        return earthquakes.filter { eq ->
            eq.magnitude in magMin..magMax &&
                filter.region.predicate(eq) &&
                (cutoff == 0L || eq.time >= cutoff) &&
                (!filter.tsunamiOnly || eq.tsunami)
        }
    }
}
