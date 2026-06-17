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
        // No minmagnitude filter here — the list fetches all quakes in the window
        // and uses magnitude >= 7.5 purely as a UI highlight in EarthquakeAdapter.
        @Query("orderby") orderBy: String = "time"
    ): EarthquakeResponse
}