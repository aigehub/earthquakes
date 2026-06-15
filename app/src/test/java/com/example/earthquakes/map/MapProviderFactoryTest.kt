package com.example.earthquakes.map

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MapProviderFactoryTest {

    @Before
    fun setup() {
        MapProviderFactory.clearRegistry()
    }

    @After
    fun tearDown() {
        MapProviderFactory.clearRegistry()
    }

    @Test
    fun `register and create provider`() {
        val mockProvider = object : IMapProvider {
            override val mapType = MapType.GOOGLE_MAPS
            override val displayName = "Google Maps"
            override fun initialize(container: android.view.ViewGroup, lifecycleOwner: androidx.lifecycle.LifecycleOwner) {}
            override fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String?) {}
            override fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float) {}
            override fun onDestroy() {}
        }
        MapProviderFactory.register(MapType.GOOGLE_MAPS) { mockProvider }

        val created = MapProviderFactory.create(MapType.GOOGLE_MAPS)
        assertEquals(MapType.GOOGLE_MAPS, created.mapType)
    }

    @Test
    fun `availableProviders returns registered types`() {
        MapProviderFactory.register(MapType.GOOGLE_MAPS) { throw NotImplementedError() }
        MapProviderFactory.register(MapType.BAIDU_MAPS) { throw NotImplementedError() }

        val providers = MapProviderFactory.availableProviders()
        assertEquals(2, providers.size)
        assertTrue(providers.contains(MapType.GOOGLE_MAPS))
        assertTrue(providers.contains(MapType.BAIDU_MAPS))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `create unregistered type throws exception`() {
        MapProviderFactory.create(MapType.GOOGLE_MAPS)
    }

    @Test
    fun `clearRegistry removes all providers`() {
        MapProviderFactory.register(MapType.GOOGLE_MAPS) { throw NotImplementedError() }
        MapProviderFactory.clearRegistry()
        assertTrue(MapProviderFactory.availableProviders().isEmpty())
    }
}