package com.example.earthquakes.map.google

import android.content.Context
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapType
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class GoogleMapsProvider(private val context: Context) : IMapProvider {

    override val mapType: MapType = MapType.GOOGLE_MAPS
    override val displayName: String = "Google Maps"

    private var mapView: MapView? = null

    override fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner) {
        mapView = MapView(container.context).apply {
            onCreate(null)
            onResume()
        }
        mapView?.getMapAsync { googleMap ->
            // Map ready - no-op, markers added via addMarker
        }
        container.addView(mapView)
    }

    override fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String?) {
        mapView?.getMapAsync { googleMap ->
            val latLng = LatLng(latitude, longitude)
            googleMap.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title(title)
                    .snippet(snippet)
            )
        }
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float) {
        mapView?.getMapAsync { googleMap ->
            val latLng = LatLng(latitude, longitude)
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoomLevel))
        }
    }

    override fun onDestroy() {
        mapView?.onDestroy()
        mapView = null
    }
}