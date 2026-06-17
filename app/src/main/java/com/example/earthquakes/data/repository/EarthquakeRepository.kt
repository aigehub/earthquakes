package com.example.earthquakes.data.repository

import com.example.earthquakes.data.api.UsgsApiService
import com.example.earthquakes.data.dto.toDomain
import com.example.earthquakes.domain.model.Earthquake

class EarthquakeRepository(private val apiService: UsgsApiService) {

    /**
     * Fetches all earthquakes in [startTime, endTime] (no magnitude filter at the
     * data-source level). High-magnitude earthquakes (>= 7.5) are visually
     * distinguished in the list UI; the filter lives there, not here.
     */
    suspend fun fetchEarthquakes(
        startTime: String,
        endTime: String
    ): List<Earthquake> {
        val response = apiService.getEarthquakes(
            startTime = startTime,
            endTime = endTime
        )
        return response.features.map { it.toDomain() }
    }
}