package com.example.earthquakes.ui.list

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.domain.model.Earthquake
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EarthquakeListViewModel(private val repository: EarthquakeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<EarthquakeListUiState>(EarthquakeListUiState.Loading)
    val uiState: StateFlow<EarthquakeListUiState> = _uiState.asStateFlow()

    init {
        Log.d(TAG, "init: starting loadEarthquakes()")
        loadEarthquakes()
    }

    fun loadEarthquakes() {
        Log.d(TAG, "loadEarthquakes: enter")
        viewModelScope.launch {
            _uiState.value = EarthquakeListUiState.Loading
            try {
                val endTime = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val calendar = java.util.Calendar.getInstance()
                calendar.add(java.util.Calendar.MONTH, -1)
                val startTime = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

                Log.d(TAG, "loadEarthquakes: requesting USGS start=$startTime end=$endTime")
                val earthquakes = repository.fetchEarthquakes(startTime, endTime)
                Log.d(TAG, "loadEarthquakes: success count=${earthquakes.size}")
                _uiState.value = EarthquakeListUiState.Success(earthquakes)
            } catch (e: Exception) {
                Log.e(TAG, "loadEarthquakes: FAILED", e)
                _uiState.value = EarthquakeListUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    /**
     * Returns earthquakes with magnitude >= 7.5 for visual distinction.
     */
    fun isHighMagnitude(earthquake: Earthquake): Boolean {
        return earthquake.magnitude >= 7.5
    }

    companion object {
        private const val TAG = "EarthquakeVM"
    }
}

class EarthquakeListViewModelFactory(
    private val repository: EarthquakeRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EarthquakeListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EarthquakeListViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
