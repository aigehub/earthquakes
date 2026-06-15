package com.example.earthquakes.ui.list

import com.example.earthquakes.domain.model.Earthquake

sealed interface EarthquakeListUiState {
    data object Loading : EarthquakeListUiState
    data class Success(val earthquakes: List<Earthquake>) : EarthquakeListUiState
    data class Error(val message: String) : EarthquakeListUiState
}