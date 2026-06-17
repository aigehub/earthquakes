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
class EarthquakeListViewModelFilterTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: EarthquakeRepository = mockk()
    private lateinit var viewModel: EarthquakeListViewModel

    private val now = System.currentTimeMillis()

    private val sample = listOf(
        Earthquake("1", 7.8, "Turkey", now - 1_000L, 0.0, 0.0, 10.0, true, "red", ""),
        Earthquake("2", 7.0, "Japan", now - 1_000L, 0.0, 0.0, 10.0, false, null, ""),
        Earthquake("3", 6.5, "China", now - 3 * 86_400_000L, 0.0, 0.0, 10.0, true, null, ""),
        Earthquake("4", 5.0, "Indonesia", now - 10 * 86_400_000L, 0.0, 0.0, 10.0, false, null, ""),
        Earthquake("6", 8.2, "中国新疆", now - 200L, 0.0, 0.0, 10.0, true, "red", ""),
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun loadAndAdvance() {
        coEvery { repository.fetchEarthquakes(any(), any()) } returns sample
        viewModel = EarthquakeListViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `setFilter M7_5 emits Success with only high-magnitude quakes`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(EarthquakeFilter(magnitude = MagnitudeRange.M7_5))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(listOf("1", "6"), state.earthquakes.map { it.id })
    }

    @Test
    fun `setFilter CHINA emits Success with China earthquakes only`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(EarthquakeFilter(region = Region.CHINA))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(listOf("3", "6"), state.earthquakes.map { it.id })
    }

    @Test
    fun `setFilter tsunamiOnly emits Success with tsunami quakes only`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(EarthquakeFilter(tsunamiOnly = true))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(listOf("1", "3", "6"), state.earthquakes.map { it.id })
    }

    @Test
    fun `setFilter DAY_7 limits to events within 7 days`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(EarthquakeFilter(timeWindow = TimeWindow.DAY_7))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(listOf("1", "2", "3", "6"), state.earthquakes.map { it.id })
    }

    @Test
    fun `setFilter with no matches still emits Success with empty list`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(
            EarthquakeFilter(magnitude = MagnitudeRange.M4_5, region = Region.USA, timeWindow = TimeWindow.DAY_1),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is EarthquakeListUiState.Success)
        assertTrue((state as EarthquakeListUiState.Success).earthquakes.isEmpty())
    }

    @Test
    fun `filter StateFlow defaults to no constraints`() = runTest(testDispatcher) {
        loadAndAdvance()
        assertEquals(EarthquakeFilter(), viewModel.filter.value)
    }

    @Test
    fun `combined filter intersects conditions`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(
            EarthquakeFilter(
                magnitude = MagnitudeRange.M7_5,
                tsunamiOnly = true,
                timeWindow = TimeWindow.DAY_7,
            )
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(listOf("1", "6"), state.earthquakes.map { it.id })
    }

    @Test
    fun `setFilter back to ALL restores full list`() = runTest(testDispatcher) {
        loadAndAdvance()
        viewModel.setFilter(EarthquakeFilter(magnitude = MagnitudeRange.M7_5))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setFilter(EarthquakeFilter())
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as EarthquakeListUiState.Success
        assertEquals(sample.map { it.id }, state.earthquakes.map { it.id })
    }
}
