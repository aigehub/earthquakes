package com.example.earthquakes.map

import android.content.Context

object MapPreference {
    private const val PREFS_NAME = "map_preferences"
    private const val KEY_MAP_TYPE = "selected_map_type"

    fun getSelectedMapType(context: Context): MapType {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = prefs.getString(KEY_MAP_TYPE, MapType.GOOGLE_MAPS.key) ?: MapType.GOOGLE_MAPS.key
        return MapType.entries.find { it.key == key } ?: MapType.GOOGLE_MAPS
    }

    fun saveSelectedMapType(context: Context, mapType: MapType) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MAP_TYPE, mapType.key).apply()
    }
}