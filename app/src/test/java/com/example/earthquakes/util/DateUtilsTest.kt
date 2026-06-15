package com.example.earthquakes.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DateUtilsTest {

    @Test
    fun `formatEpochMillis formats date without seconds by default`() {
        // 2023-12-07 14:16:30 UTC -> format without seconds
        val epochMillis = 1701953790000L
        val result = DateUtils.formatEpochMillis(epochMillis)
        // Result depends on system timezone, just verify format pattern
        val regex = Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")
        assert(regex.matches(result)) { "Expected yyyy-MM-dd HH:mm format, got: $result" }
    }

    @Test
    fun `formatEpochMillis formats date with seconds when requested`() {
        val epochMillis = 1701953790000L
        val result = DateUtils.formatEpochMillis(epochMillis, includeSeconds = true)
        val regex = Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")
        assert(regex.matches(result)) { "Expected yyyy-MM-dd HH:mm:ss format, got: $result" }
    }
}