package com.example.earthquakes.map

import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner

interface IMapProvider {
    val mapType: MapType
    val displayName: String

    fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner)
    fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String? = null)
    fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float)
    fun onDestroy()
}