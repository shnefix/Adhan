package com.example.prayeralarm.ui.locations

import com.example.prayeralarm.data.local.FakeLocationDao
import com.example.prayeralarm.data.location.LookupResult
import com.example.prayeralarm.data.repository.FakeLocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationsViewModelTest {
    private val viewModel by lazy { LocationsViewModel(FakeLocationRepository(FakeLocationDao())) }
    private val mahdia = LookupResult("Mahdia", 35.5047, 11.0622, "Africa/Tunis")
    private val paris = LookupResult("Paris", 48.8566, 2.3522, "Europe/Paris")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a found place is saved and becomes active`() {
        viewModel.addAndSelect(mahdia)
        viewModel.addAndSelect(paris)
        assertEquals(2, viewModel.uiState.value.locations.size)
        assertEquals("Paris", viewModel.uiState.value.activeLocation?.name)
    }

    @Test
    fun `the same city found again is reused, a distant namesake is not`() {
        viewModel.addAndSelect(mahdia)
        viewModel.addAndSelect(paris)
        viewModel.addAndSelect(mahdia.copy(latitude = 35.51))
        assertEquals(2, viewModel.uiState.value.locations.size)
        assertEquals("Mahdia", viewModel.uiState.value.activeLocation?.name)

        viewModel.addAndSelect(paris.copy(latitude = 33.66, longitude = -95.55, timeZoneId = "America/Chicago"))
        assertEquals(3, viewModel.uiState.value.locations.size)
    }
}
