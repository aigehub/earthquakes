package com.example.earthquakes.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.domain.model.Earthquake
import com.example.earthquakes.map.MapPreference
import com.example.earthquakes.map.MapType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EarthquakeDetailViewModel(
    application: Application,
    private val repository: EarthquakeRepository,
    private val earthquakeId: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EarthquakeDetailUiState())
    val uiState: StateFlow<EarthquakeDetailUiState> = _uiState.asStateFlow()

    init {
        loadEarthquakeDetail()
    }

    private fun loadEarthquakeDetail() {
        viewModelScope.launch {
            try {
                val endTime = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val calendar = java.util.Calendar.getInstance()
                calendar.add(java.util.Calendar.MONTH, -1)
                val startTime = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

                val earthquakes = repository.fetchEarthquakes(startTime, endTime)
                val earthquake = earthquakes.find { it.id == earthquakeId }

                val selectedMapType = MapPreference.getSelectedMapType(getApplication())

                _uiState.value = EarthquakeDetailUiState(
                    earthquake = earthquake,
                    selectedMapType = selectedMapType,
                    isLoading = false,
                    error = if (earthquake == null) "Earthquake not found" else null
                )
            } catch (e: Exception) {
                _uiState.value = EarthquakeDetailUiState(
                    isLoading = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    fun switchMapType(mapType: MapType) {
        MapPreference.saveSelectedMapType(getApplication(), mapType)
        _uiState.value = _uiState.value.copy(selectedMapType = mapType)
    }
}

class EarthquakeDetailViewModelFactory(
    private val application: Application,
    private val repository: EarthquakeRepository,
    private val earthquakeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EarthquakeDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EarthquakeDetailViewModel(application, repository, earthquakeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}