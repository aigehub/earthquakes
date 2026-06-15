package com.example.earthquakes.ui.list

import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.domain.model.Earthquake
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EarthquakeListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: EarthquakeRepository = mockk()
    private lateinit var viewModel: EarthquakeListViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading then Success`() = runTest(testDispatcher) {
        val earthquakes = listOf(
            Earthquake("1", 7.1, "Place A", 1000L, 0.0, 0.0, 10.0, false, null, "url")
        )
        coEvery { repository.fetchEarthquakes(any(), any()) } returns earthquakes

        viewModel = EarthquakeListViewModel(repository)

        assertEquals(EarthquakeListUiState.Loading, viewModel.uiState.value)

        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is EarthquakeListUiState.Success)
        val success = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(1, success.earthquakes.size)
    }

    @Test
    fun `error state on exception`() = runTest(testDispatcher) {
        coEvery { repository.fetchEarthquakes(any(), any()) } throws RuntimeException("Network error")

        viewModel = EarthquakeListViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is EarthquakeListUiState.Error)
        val error = viewModel.uiState.value as EarthquakeListUiState.Error
        assertEquals("Network error", error.message)
    }

    @Test
    fun `isHighMagnitude returns true for magnitude at least 7_5`() {
        val earthquake = Earthquake("1", 7.5, "Place", 1000L, 0.0, 0.0, 10.0, false, null, "url")
        viewModel = EarthquakeListViewModel(repository)
        assertTrue(viewModel.isHighMagnitude(earthquake))
    }

    @Test
    fun `isHighMagnitude returns false for magnitude below 7_5`() {
        val earthquake = Earthquake("1", 7.4, "Place", 1000L, 0.0, 0.0, 10.0, false, null, "url")
        viewModel = EarthquakeListViewModel(repository)
        assertEquals(false, viewModel.isHighMagnitude(earthquake))
    }
}