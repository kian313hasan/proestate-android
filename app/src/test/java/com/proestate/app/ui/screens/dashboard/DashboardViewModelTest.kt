package com.proestate.app.ui.screens.dashboard

import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.test.FakeDashboardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.After
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var dashboardRepo: FakeDashboardRepository
    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setup() {
        dashboardRepo = FakeDashboardRepository()
        viewModel = DashboardViewModel(dashboardRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.summary.totalProperties)
        assertEquals(0, state.summary.totalUnits)
        assertEquals(BigDecimal.ZERO, state.summary.totalCollectedRevenue)
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadDashboard success updates summary`() = runTest {
        val summary = DashboardSummary(
            totalProperties = 5,
            totalUnits = 20,
            occupiedUnits = 15,
            vacantUnits = 3,
            maintenanceUnits = 2,
            occupancyRatePercentage = 75.0,
            totalCollectedRevenue = BigDecimal("150000"),
            totalOverdueAmount = BigDecimal("5000"),
            totalExpenses = BigDecimal("10000"),
            netOperatingIncome = BigDecimal("135000"),
            openMaintenanceRequestsCount = 3,
            currencyCode = "USD"
        )
        dashboardRepo.setSummary(summary)

        viewModel.loadDashboard("org-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(5, state.summary.totalProperties)
        assertEquals(20, state.summary.totalUnits)
        assertEquals(BigDecimal("150000"), state.summary.totalCollectedRevenue)
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadDashboard failure shows error`() = runTest {
        dashboardRepo.setShouldFail(true, "DB error")

        viewModel.loadDashboard("org-1")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
