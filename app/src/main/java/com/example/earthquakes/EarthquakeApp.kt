package com.example.earthquakes

import android.app.Application
import android.util.Log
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
        Log.d(TAG, "onCreate: enter")

        // Initialize Baidu Maps SDK
        try {
            SDKInitializer.setAgreePrivacy(this, true)
            SDKInitializer.initialize(this)
            Log.d(TAG, "onCreate: Baidu SDK initialized")
        } catch (t: Throwable) {
            Log.e(TAG, "onCreate: Baidu SDK init failed", t)
        }

        // Register map providers
        MapProviderFactory.register(MapType.GOOGLE_MAPS) {
            GoogleMapsProvider(this)
        }
        MapProviderFactory.register(MapType.BAIDU_MAPS) {
            BaiduMapsProvider(this)
        }
        Log.d(TAG, "onCreate: done")
    }

    companion object {
        private const val TAG = "EarthquakeApp"
    }
}