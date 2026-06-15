package com.example.earthquakes.data.dto

import com.google.gson.annotations.SerializedName

data class FeatureProperties(
    val mag: Double,
    val place: String,
    val time: Long,
    val tsunami: Int,
    val alert: String?,
    val url: String,
    val title: String
)