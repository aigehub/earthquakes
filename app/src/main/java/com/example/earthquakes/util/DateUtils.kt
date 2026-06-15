package com.example.earthquakes.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {

    private val listDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val detailDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun formatEpochMillis(epochMillis: Long, includeSeconds: Boolean = false): String {
        val date = Date(epochMillis)
        return if (includeSeconds) {
            detailDateFormat.format(date)
        } else {
            listDateFormat.format(date)
        }
    }
}