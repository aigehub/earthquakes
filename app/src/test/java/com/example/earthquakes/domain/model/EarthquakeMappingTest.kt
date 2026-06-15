package com.example.earthquakes.domain.model

import com.example.earthquakes.data.dto.Feature
import com.example.earthquakes.data.dto.FeatureGeometry
import com.example.earthquakes.data.dto.FeatureProperties
import com.example.earthquakes.data.dto.toDomain
import org.junit.Assert.assertEquals
import org.junit.Test

class EarthquakeMappingTest {

    @Test
    fun `Feature maps to Earthquake correctly`() {
        val feature = Feature(
            id = "us7000lgwp",
            properties = FeatureProperties(
                mag = 7.1,
                place = "118 km S of Isangel, Vanuatu",
                time = 1701953790184,
                tsunami = 1,
                alert = "green",
                url = "https://earthquake.usgs.gov/earthquakes/eventpage/us7000lgwp",
                title = "M 7.1 - 118 km S of Isangel, Vanuatu"
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(169.3089, -20.6152, 48.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals("us7000lgwp", earthquake.id)
        assertEquals(7.1, earthquake.magnitude, 0.001)
        assertEquals("118 km S of Isangel, Vanuatu", earthquake.place)
        assertEquals(1701953790184, earthquake.time)
        assertEquals(-20.6152, earthquake.latitude, 0.001)
        assertEquals(169.3089, earthquake.longitude, 0.001)
        assertEquals(48.0, earthquake.depth, 0.001)
        assertEquals(true, earthquake.tsunami)
        assertEquals("green", earthquake.alertLevel)
        assertEquals("https://earthquake.usgs.gov/earthquakes/eventpage/us7000lgwp", earthquake.url)
    }

    @Test
    fun `Feature with no tsunami maps tsunami to false`() {
        val feature = Feature(
            id = "us7000abc",
            properties = FeatureProperties(
                mag = 7.0,
                place = "Test Place",
                time = 1000L,
                tsunami = 0,
                alert = null,
                url = "https://example.com",
                title = "M 7.0 - Test"
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(0.0, 0.0, 10.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals(false, earthquake.tsunami)
        assertEquals(null, earthquake.alertLevel)
    }

    @Test
    fun `Feature with zero magnitude maps correctly`() {
        val feature = Feature(
            id = "us7000zero",
            properties = FeatureProperties(
                mag = 0.0,
                place = "",
                time = 0L,
                tsunami = 0,
                alert = null,
                url = "",
                title = ""
            ),
            geometry = FeatureGeometry(
                type = "Point",
                coordinates = listOf(1.0, 2.0, 3.0)
            )
        )

        val earthquake = feature.toDomain()

        assertEquals(0.0, earthquake.magnitude, 0.001)
        assertEquals(1.0, earthquake.longitude, 0.001)
        assertEquals(2.0, earthquake.latitude, 0.001)
        assertEquals(3.0, earthquake.depth, 0.001)
    }
}