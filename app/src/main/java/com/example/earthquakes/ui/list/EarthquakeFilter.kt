package com.example.earthquakes.ui.list

import com.example.earthquakes.domain.model.Earthquake

/**
 * Holds the currently active filter selection on the earthquake list screen.
 * Each field defaults to "no constraint" so the unfiltered list is the initial state.
 */
data class EarthquakeFilter(
    val magnitude: MagnitudeRange = MagnitudeRange.ALL,
    val region: Region = Region.ALL,
    val timeWindow: TimeWindow = TimeWindow.ALL,
    val tsunamiOnly: Boolean = false,
)

/**
 * Magnitude buckets the user can filter by.
 * M4_5 roughly corresponds to "felt"; M5_5 to "damaging"; M6_0 to "destructive";
 * M7_5 is the same threshold used for the high-magnitude visual highlight.
 */
enum class MagnitudeRange(val label: String, val min: Double, val max: Double) {
    ALL("全部", 0.0, 10.0),
    M4_5("≥ 4.5", 4.5, 10.0),
    M5_5("≥ 5.5", 5.5, 10.0),
    M6_0("≥ 6.0", 6.0, 10.0),
    M7_5("≥ 7.5", 7.5, 10.0),
}

/**
 * Region filter — matches against the free-text `place` field returned by USGS.
 * Predicate-based so adding new regions does not require touching the engine.
 */
enum class Region(val label: String, val predicate: (Earthquake) -> Boolean) {
    ALL("全部", { true }),
    CHINA("中国大陆", { eq ->
        eq.place.contains("China", ignoreCase = true) ||
            eq.place.contains("中国")
    }),
    JAPAN("日本", { eq -> eq.place.contains("Japan", ignoreCase = true) }),
    USA("美国/阿拉斯加", { eq ->
        eq.place.contains("CA", ignoreCase = true) ||
            eq.place.contains("USA", ignoreCase = true) ||
            eq.place.contains("Alaska", ignoreCase = true)
    }),
    INDONESIA("印尼", { eq -> eq.place.contains("Indonesia", ignoreCase = true) }),
    OTHER("其他", { true }),
}

/**
 * Time window relative to "now". `days == 0` means "no time filter".
 */
enum class TimeWindow(val label: String, val days: Int) {
    ALL("全部", 0),
    DAY_1("24 小时", 1),
    DAY_7("7 天", 7),
    DAY_30("30 天", 30),
}
