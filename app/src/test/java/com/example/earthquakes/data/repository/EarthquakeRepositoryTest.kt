package com.example.earthquakes.data.repository

import com.example.earthquakes.data.api.UsgsApiService
import com.example.earthquakes.data.dto.EarthquakeResponse
import com.example.earthquakes.data.dto.Feature
import com.example.earthquakes.data.dto.FeatureGeometry
import com.example.earthquakes.data.dto.FeatureProperties
import com.example.earthquakes.data.dto.Metadata
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarthquakeRepositoryTest {

    private val apiService: UsgsApiService = mockk()
    private val repository = EarthquakeRepository(apiService)

    @Test
    fun `fetchEarthquakes returns mapped domain models`() = runTest {
        val feature = Feature(
            id = "us7000test",
            properties = FeatureProperties(
                mag = 7.5,
                place = "Test Location",
                time = 1701953790184,
                tsunami = 1,
                alert = "red",
                url = "https://earthquake.usgs.gov/test",
                title = "M 7.5 - Test Location"
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(100.0, 20.0, 35.0)
            )
        )
        val response = EarthquakeResponse(
            type = "FeatureCollection",
            metadata = Metadata(0, "", "", 200, 1),
            features = listOf(feature)
        )
        coEvery { apiService.getEarthquakes(startTime = "2024-01-01", endTime = "2024-12-31", minMagnitude = 7) } returns response

        val result = repository.fetchEarthquakes("2024-01-01", "2024-12-31")

        assertEquals(1, result.size)
        assertEquals("us7000test", result[0].id)
        assertEquals(7.5, result[0].magnitude, 0.001)
        assertEquals(100.0, result[0].longitude, 0.001)
        assertEquals(20.0, result[0].latitude, 0.001)
        assertTrue(result[0].tsunami)
    }

    @Test
    fun `fetchEarthquakes with custom minMagnitude passes it to API`() = runTest {
        val response = EarthquakeResponse(
            type = "FeatureCollection",
            metadata = Metadata(0, "", "", 200, 0),
            features = emptyList()
        )
        coEvery { apiService.getEarthquakes(startTime = "2024-01-01", endTime = "2024-12-31", minMagnitude = 5) } returns response

        val result = repository.fetchEarthquakes("2024-01-01", "2024-12-31", minMagnitude = 5)

        assertEquals(0, result.size)
    }

    @Test
    fun `fetchEarthquakes propagates API exceptions`() = runTest {
        coEvery { apiService.getEarthquakes(any(), any(), any()) } throws RuntimeException("Network error")

        try {
            repository.fetchEarthquakes("2024-01-01", "2024-12-31")
            org.junit.Assert.fail("Expected RuntimeException")
        } catch (e: RuntimeException) {
            assertEquals("Network error", e.message)
        }
    }
}