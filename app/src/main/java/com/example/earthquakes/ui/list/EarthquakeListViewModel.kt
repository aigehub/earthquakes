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

    /**
     * Currently active filter. Defaults to "no constraints" so the first emit
     * shows the full unfiltered list. Not persisted — resets to defaults when
     * the ViewModel is recreated (process death, configuration change on a new VM scope).
     */
    private val _filter = MutableStateFlow(EarthquakeFilter())
    val filter: StateFlow<EarthquakeFilter> = _filter.asStateFlow()

    /**
     * Cache of the full unfiltered list returned by the repository.
     * Filter changes re-derive Success from this cache so the network is only
     * hit once per loadEarthquakes().
     */
    private var allEarthquakes: List<Earthquake> = emptyList()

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
                allEarthquakes = earthquakes
                emitFilteredSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "loadEarthquakes: FAILED", e)
                _uiState.value = EarthquakeListUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    /**
     * Replace the active filter and re-emit Success with the filtered subset.
     * Safe to call before data has loaded — no-op in that case so we never
     * clobber a Loading or Error state with an empty Success.
     */
    fun setFilter(newFilter: EarthquakeFilter) {
        _filter.value = newFilter
        if (allEarthquakes.isNotEmpty()) {
            emitFilteredSuccess()
        }
    }

    private fun emitFilteredSuccess() {
        val filtered = EarthquakeFilterEngine.apply(
            earthquakes = allEarthquakes,
            filter = _filter.value,
            now = System.currentTimeMillis(),
        )
        _uiState.value = EarthquakeListUiState.Success(filtered)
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
