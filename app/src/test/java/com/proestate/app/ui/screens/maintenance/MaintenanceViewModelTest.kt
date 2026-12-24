package com.proestate.app.ui.screens.maintenance

import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.test.FakePropertyRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.After
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var operationsRepo: FakeOperationsRepository
    private lateinit var propertyRepo: FakePropertyRepository
    private lateinit var viewModel: MaintenanceViewModel

    @Before
    fun setup() {
        operationsRepo = FakeOperationsRepository()
        propertyRepo = FakePropertyRepository()
        viewModel = MaintenanceViewModel(operationsRepo, propertyRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.requests.isEmpty())
        assertTrue(state.filteredRequests.isEmpty())
        assertTrue(state.units.isEmpty())
        assertNull(state.selectedStatus)
        assertNull(state.selectedPriority)
        assertNull(state.errorMessage)
        assertFalse(state.isCreating)
        assertFalse(state.isUpdating)
    }

    @Test
    fun `loadRequests success updates requests and filtered`() = runTest {
        val request = MaintenanceRequest(
            id = "maint-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property A",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal("500"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        operationsRepo.addMaintenanceRequest(request)

        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.requests.size)
        assertEquals(1, state.filteredRequests.size)
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadRequests failure shows error`() = runTest {
        operationsRepo.setShouldFail(true, "DB error")

        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `createRequest with blank unit shows error`() = runTest {
        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        viewModel.createRequest(
            unitId = "",
            tenantId = "tenant-1",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            onSuccess = {}
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.maint_unit_required), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `createRequest success updates state`() = runTest {
        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        var callbackInvoked = false
        viewModel.createRequest(
            unitId = "unit-1",
            tenantId = "tenant-1",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCreating)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `updateMaintenanceStatus success`() = runTest {
        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        val request = MaintenanceRequest(
            id = "maint-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property A",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal("500"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        operationsRepo.addMaintenanceRequest(request)

        var callbackInvoked = false
        viewModel.updateMaintenanceStatus(
            requestId = "maint-1",
            newStatus = MaintenanceStatus.IN_PROGRESS,
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isUpdating)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `filterByStatus filters requests`() = runTest {
        val request1 = MaintenanceRequest(
            id = "maint-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property A",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal("500"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        val request2 = MaintenanceRequest(
            id = "maint-2",
            organizationId = "org-1",
            unitId = "unit-2",
            unitNumber = "102",
            propertyName = "Property A",
            tenantId = "tenant-2",
            tenantName = "Tenant 2",
            title = "Fix Heater",
            description = "Heater not working",
            priority = MaintenancePriority.MEDIUM,
            status = MaintenanceStatus.IN_PROGRESS,
            assignedTo = null,
            estimatedCost = BigDecimal("300"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        operationsRepo.addMaintenanceRequest(request1)
        operationsRepo.addMaintenanceRequest(request2)

        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        viewModel.filterByStatus(MaintenanceStatus.OPEN)

        assertEquals(1, viewModel.uiState.value.filteredRequests.size)
        assertEquals(MaintenanceStatus.OPEN, viewModel.uiState.value.filteredRequests[0].status)
        assertEquals(MaintenanceStatus.OPEN, viewModel.uiState.value.selectedStatus)
    }

    @Test
    fun `filterByPriority filters requests`() = runTest {
        val request1 = MaintenanceRequest(
            id = "maint-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property A",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            title = "Fix AC",
            description = "AC not working",
            priority = MaintenancePriority.HIGH,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal("500"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        val request2 = MaintenanceRequest(
            id = "maint-2",
            organizationId = "org-1",
            unitId = "unit-2",
            unitNumber = "102",
            propertyName = "Property A",
            tenantId = "tenant-2",
            tenantName = "Tenant 2",
            title = "Fix Heater",
            description = "Heater not working",
            priority = MaintenancePriority.LOW,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal("300"),
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        operationsRepo.addMaintenanceRequest(request1)
        operationsRepo.addMaintenanceRequest(request2)

        viewModel.loadRequests("org-1")
        advanceUntilIdle()

        viewModel.filterByPriority(MaintenancePriority.HIGH)

        assertEquals(1, viewModel.uiState.value.filteredRequests.size)
        assertEquals(MaintenancePriority.HIGH, viewModel.uiState.value.filteredRequests[0].priority)
        assertEquals(MaintenancePriority.HIGH, viewModel.uiState.value.selectedPriority)
    }

    @Test
    fun `clearError clears error message`() = runTest {
        operationsRepo.setShouldFail(true, "Error")
        viewModel.loadRequests("org-1")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
