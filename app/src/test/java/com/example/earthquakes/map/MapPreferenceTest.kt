package com.example.earthquakes.map

import org.junit.Assert.assertEquals
import org.junit.Test

class MapPreferenceTest {

    @Test
    fun `MapType key matches expected values`() {
        assertEquals("google_maps", MapType.GOOGLE_MAPS.key)
        assertEquals("baidu_maps", MapType.BAIDU_MAPS.key)
    }

    @Test
    fun `MapType label matches expected values`() {
        assertEquals("Google Maps", MapType.GOOGLE_MAPS.label)
        assertEquals("百度地图", MapType.BAIDU_MAPS.label)
    }

    @Test
    fun `MapType entries find by key`() {
        val found = MapType.entries.find { it.key == "google_maps" }
        assertEquals(MapType.GOOGLE_MAPS, found)
    }
}