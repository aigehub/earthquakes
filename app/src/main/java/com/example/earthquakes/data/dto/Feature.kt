package com.example.earthquakes.data.dto

import com.example.earthquakes.domain.model.Earthquake

data class Feature(
    val id: String,
    val properties: FeatureProperties,
    val geometry: FeatureGeometry
)

/**
 * Maps a GeoJSON Feature to the Earthquake domain model.
 * GeoJSON coordinates order: [longitude, latitude, depth]
 */
fun Feature.toDomain() = Earthquake(
    id = id,
    magnitude = properties.mag,
    place = properties.place,
    time = properties.time,
    longitude = geometry.coordinates[0],
    latitude = geometry.coordinates[1],
    depth = geometry.coordinates[2],
    tsunami = properties.tsunami == 1,
    alertLevel = properties.alert,
    url = properties.url
)