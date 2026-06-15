package com.example.earthquakes.data.api

import com.example.earthquakes.data.dto.EarthquakeResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface UsgsApiService {
    @GET("query")
    suspend fun getEarthquakes(
        @Query("format") format: String = "geojson",
        @Query("starttime") startTime: String,
        @Query("endtime") endTime: String,
        @Query("minmagnitude") minMagnitude: Int = 7
    ): EarthquakeResponse
}