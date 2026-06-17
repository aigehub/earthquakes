package com.example.earthquakes.ui.list

import com.example.earthquakes.domain.model.Earthquake
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarthquakeFilterEngineTest {

    private val now = 1_700_000_000_000L

    private fun earthquake(
        id: String = "id",
        magnitude: Double = 5.0,
        place: String = "Place",
        time: Long = now - 1_000L,
        tsunami: Boolean = false,
    ) = Earthquake(
        id = id,
        magnitude = magnitude,
        place = place,
        time = time,
        latitude = 0.0,
        longitude = 0.0,
        depth = 10.0,
        tsunami = tsunami,
        alertLevel = null,
        url = "",
    )

    private val sample = listOf(
        earthquake(id = "1", magnitude = 7.8, place = "Turkey", tsunami = true, time = now - 1_000L),
        earthquake(id = "2", magnitude = 7.0, place = "Japan", time = now - 1_000L),
        earthquake(id = "3", magnitude = 6.5, place = "China", tsunami = true, time = now - 3 * 86_400_000L),
        earthquake(id = "4", magnitude = 5.0, place = "Indonesia", time = now - 10 * 86_400_000L),
        earthquake(id = "5", magnitude = 4.5, place = "Alaska", time = now - 20 * 86_400_000L),
        earthquake(id = "6", magnitude = 8.2, place = "中国新疆", tsunami = true, time = now - 200L),
    )

    @Test
    fun `ALL filter returns original list unchanged`() {
        val result = EarthquakeFilterEngine.apply(sample, EarthquakeFilter(), now)
        assertEquals(sample, result)
    }

    @Test
    fun `magnitude M7_5 keeps only earthquakes at or above 7_5`() {
        val filter = EarthquakeFilter(magnitude = MagnitudeRange.M7_5)
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertEquals(listOf("1", "6"), result.map { it.id })
    }

    @Test
    fun `magnitude M5_5 boundary inclusive`() {
        val data = listOf(
            earthquake(id = "lo", magnitude = 5.49),
            earthquake(id = "hi", magnitude = 5.5),
        )
        val filter = EarthquakeFilter(magnitude = MagnitudeRange.M5_5)
        val result = EarthquakeFilterEngine.apply(data, filter, now)
        assertEquals(listOf("hi"), result.map { it.id })
    }

    @Test
    fun `region CHINA matches both English and Chinese place names`() {
        val filter = EarthquakeFilter(region = Region.CHINA)
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertEquals(listOf("3", "6"), result.map { it.id })
    }

    @Test
    fun `region JAPAN keeps only Japan earthquakes`() {
        val filter = EarthquakeFilter(region = Region.JAPAN)
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertEquals(listOf("2"), result.map { it.id })
    }

    @Test
    fun `timeWindow DAY_7 keeps only events within last 7 days`() {
        val filter = EarthquakeFilter(timeWindow = TimeWindow.DAY_7)
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        // 1, 2, 3 are within 7 days (3-day, <1s, <1s offsets); 4 (10d) and 5 (20d) excluded.
        assertEquals(listOf("1", "2", "3", "6"), result.map { it.id })
    }

    @Test
    fun `tsunamiOnly keeps only events flagged as tsunami`() {
        val filter = EarthquakeFilter(tsunamiOnly = true)
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertEquals(listOf("1", "3", "6"), result.map { it.id })
    }

    @Test
    fun `combined filter intersects all conditions`() {
        val filter = EarthquakeFilter(
            magnitude = MagnitudeRange.M7_5,
            tsunamiOnly = true,
            timeWindow = TimeWindow.DAY_7,
        )
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertEquals(listOf("1", "6"), result.map { it.id })
    }

    @Test
    fun `combined filter with no matches returns empty list`() {
        // The China entries (#3 = 3d old, #6 = <1s) split across DAY_1 cutoff.
        // Use a magnitude that excludes everything in CHINA + DAY_1 (only #6 would qualify,
        // but #6 has no USA place name → Region.USA still excludes it).
        val filter = EarthquakeFilter(
            magnitude = MagnitudeRange.M4_5,
            region = Region.USA,
            timeWindow = TimeWindow.DAY_1,
        )
        val result = EarthquakeFilterEngine.apply(sample, filter, now)
        assertTrue(result.isEmpty())
    }
}
