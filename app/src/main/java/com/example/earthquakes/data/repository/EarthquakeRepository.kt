package com.example.earthquakes.data.repository

import com.example.earthquakes.data.api.UsgsApiService
import com.example.earthquakes.data.dto.toDomain
import com.example.earthquakes.domain.model.Earthquake

class EarthquakeRepository(private val apiService: UsgsApiService) {

    suspend fun fetchEarthquakes(
        startTime: String,
        endTime: String,
        minMagnitude: Int = 7
    ): List<Earthquake> {
        val response = apiService.getEarthquakes(
            startTime = startTime,
            endTime = endTime,
            minMagnitude = minMagnitude
        )
        return response.features.map { it.toDomain() }
    }
}