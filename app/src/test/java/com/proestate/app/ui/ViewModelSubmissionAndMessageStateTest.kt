package com.proestate.app.ui

import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitType
import com.proestate.app.test.FakeDashboardRepository
import com.proestate.app.test.FakeLeaseRepository
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.test.FakePropertyRepository
import com.proestate.app.ui.screens.dashboard.DashboardViewModel
import com.proestate.app.ui.screens.leases.LeaseViewModel
import com.proestate.app.ui.screens.properties.PropertyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelSubmissionAndMessageStateTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardViewModel_clearMessagesPreservesSummary_andClearStateResetsAll() = runTest {
        val repo = FakeDashboardRepository().apply {
            setSummary(DashboardSummary(totalProperties = 3, totalUnits = 10, currencyCode = "USD"))
        }
        val vm = DashboardViewModel(repo)
        vm.loadDashboard("org-1")
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.summary.totalProperties)

        repo.setShouldFail(true, "NETWORK_ERROR")
        vm.loadDashboard("org-1")
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals(3, vm.uiState.value.summary.totalProperties)

        vm.clearMessages()
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(3, vm.uiState.value.summary.totalProperties)

        vm.clearState()
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(0, vm.uiState.value.summary.totalProperties)
        assertEquals(0, vm.uiState.value.summary.totalUnits)
    }

    @Test
    fun propertyViewModel_isSubmittingResets_andClearMessagesPreservesLoadedData() = runTest {
        val propRepo = FakePropertyRepository()
        val opsRepo = FakeOperationsRepository()
        val vm = PropertyViewModel(propRepo, opsRepo)

        // Create owner success
        var ownerCreated = false
        vm.createOwner("org-1", "Owner A", "+963991111111", "111") { ownerCreated = it }
        advanceUntilIdle()
        assertTrue(ownerCreated)
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.successMessage)
        val ownerId = vm.uiState.value.owners.first().id

        // Update owner failure resets isSubmitting
        propRepo.setShouldFail(true, "PERMISSION_DENIED")
        var ownerUpdated = true
        vm.updateOwner("org-1", ownerId, "Owner B", "+963991111111", "111") { ownerUpdated = it }
        advanceUntilIdle()
        assertFalse(ownerUpdated)
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.errorMessage)

        // Create property failure resets isSubmitting
        vm.createPropertyWithOwner("org-1", "P1", PropertyType.BUILDING, "City", "Addr", ownerId, "", "")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.errorMessage)

        // Create unit failure resets isSubmitting
        vm.createUnit("org-1", "prop-1", "A-1", UnitType.RESIDENTIAL, 1, 2, 1, 100.0, BigDecimal("500"))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.errorMessage)

        // Create property success resets isSubmitting
        propRepo.setShouldFail(false)
        vm.createPropertyWithOwner("org-1", "Tower A", PropertyType.BUILDING, "Damascus", "Main", ownerId, "", "")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.successMessage)
        val propId = vm.uiState.value.properties.first().id

        // Create unit success resets isSubmitting
        vm.createUnit("org-1", propId, "101", UnitType.RESIDENTIAL, 1, 2, 1, 90.0, BigDecimal("600"))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.successMessage)

        // clearMessages keeps loaded data
        vm.clearMessages()
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.successMessage)
        assertEquals(1, vm.uiState.value.properties.size)
        assertEquals(1, vm.uiState.value.owners.size)
        assertEquals(1, vm.uiState.value.units.size)

        // clearState resets everything
        vm.clearState()
        assertTrue(vm.uiState.value.properties.isEmpty())
        assertTrue(vm.uiState.value.owners.isEmpty())
        assertTrue(vm.uiState.value.units.isEmpty())
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun leaseViewModel_isSubmittingTenantResets_andClearMessagesPreservesLoadedData() = runTest {
        val leaseRepo = FakeLeaseRepository()
        val propRepo = FakePropertyRepository()
        val vm = LeaseViewModel(leaseRepo, propRepo)

        // Create tenant success
        var created = false
        vm.createTenant("org-1", "Tenant A", "+963992222222", "222") { created = it }
        advanceUntilIdle()
        assertTrue(created)
        assertFalse(vm.uiState.value.isSubmittingTenant)
        assertNotNull(vm.uiState.value.successMessage)
        val tenantId = vm.uiState.value.tenants.first().id

        // Update tenant success
        var updated = false
        vm.updateTenant("org-1", tenantId, "Tenant A Updated", "+963992222222", "222") { updated = it }
        advanceUntilIdle()
        assertTrue(updated)
        assertFalse(vm.uiState.value.isSubmittingTenant)
        assertNotNull(vm.uiState.value.successMessage)

        // Update tenant failure resets isSubmittingTenant
        leaseRepo.setShouldFail(true, "PERMISSION_DENIED")
        var failedUpdate = true
        vm.updateTenant("org-1", tenantId, "Fail", "+963992222222", "222") { failedUpdate = it }
        advanceUntilIdle()
        assertFalse(failedUpdate)
        assertFalse(vm.uiState.value.isSubmittingTenant)
        assertNotNull(vm.uiState.value.errorMessage)

        // Create tenant failure resets isSubmittingTenant
        var failedCreate = true
        vm.createTenant("org-1", "Fail Tenant", "+963993333333", "333") { failedCreate = it }
        advanceUntilIdle()
        assertFalse(failedCreate)
        assertFalse(vm.uiState.value.isSubmittingTenant)
        assertNotNull(vm.uiState.value.errorMessage)

        // clearMessages keeps tenants
        vm.clearMessages()
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.successMessage)
        assertNull(vm.uiState.value.warningMessage)
        assertEquals(1, vm.uiState.value.tenants.size)

        // clearState resets everything
        vm.clearState()
        assertTrue(vm.uiState.value.tenants.isEmpty())
        assertFalse(vm.uiState.value.isSubmittingTenant)
    }
}
