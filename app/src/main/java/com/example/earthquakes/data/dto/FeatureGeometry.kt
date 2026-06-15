package com.example.earthquakes.data.dto

data class FeatureGeometry(
    val type: String,
    val coordinates: List<Double>  // [lng, lat, depth] per GeoJSON spec
)