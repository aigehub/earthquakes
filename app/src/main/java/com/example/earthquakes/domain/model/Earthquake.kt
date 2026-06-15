package com.example.earthquakes.domain.model

/**
 * Domain model representing an earthquake event.
 * Mapped from USGS GeoJSON Feature data.
 */
data class Earthquake(
    val id: String,
    val magnitude: Double,
    val place: String,
    val time: Long,           // epoch millis
    val latitude: Double,
    val longitude: Double,
    val depth: Double,        // km
    val tsunami: Boolean,
    val alertLevel: String?,  // "green", "yellow", "orange", "red"
    val url: String           // USGS detail page URL
)