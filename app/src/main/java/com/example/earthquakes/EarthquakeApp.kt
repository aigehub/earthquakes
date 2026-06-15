package com.example.earthquakes

import android.app.Application
import com.baidu.mapapi.SDKInitializer
import com.example.earthquakes.map.baidu.BaiduMapsProvider
import com.example.earthquakes.map.google.GoogleMapsProvider
import com.example.earthquakes.map.MapProviderFactory
import com.example.earthquakes.map.MapType

/**
 * Application class.
 * Initializes SDKs and registers map providers.
 */
class EarthquakeApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Baidu Maps SDK
        SDKInitializer.setAgreePrivacy(this, true)
        SDKInitializer.initialize(this)

        // Register map providers
        MapProviderFactory.register(MapType.GOOGLE_MAPS) {
            GoogleMapsProvider(this)
        }
        MapProviderFactory.register(MapType.BAIDU_MAPS) {
            BaiduMapsProvider(this)
        }

        // Future providers — just register here:
        // MapProviderFactory.register(MapType.AMAP) { AmapProvider(this) }
    }
}