package com.example.earthquakes.data.dto

import com.google.gson.annotations.SerializedName

data class EarthquakeResponse(
    val type: String,
    val metadata: Metadata,
    val features: List<Feature>
)

data class Metadata(
    val generated: Long,
    val url: String,
    val title: String,
    val status: Int,
    val count: Int
)