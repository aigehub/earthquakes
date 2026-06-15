package com.example.earthquakes.ui.detail

import com.example.earthquakes.domain.model.Earthquake
import com.example.earthquakes.map.MapType

data class EarthquakeDetailUiState(
    val earthquake: Earthquake? = null,
    val selectedMapType: MapType = MapType.GOOGLE_MAPS,
    val isLoading: Boolean = true,
    val error: String? = null
)