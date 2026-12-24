package com.proestate.app.ui.screens.properties

import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.test.FakePropertyRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PropertyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var propertyRepo: FakePropertyRepository
    private lateinit var operationsRepo: FakeOperationsRepository
    private lateinit var viewModel: PropertyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        propertyRepo = FakePropertyRepository()
        operationsRepo = FakeOperationsRepository()
        viewModel = PropertyViewModel(propertyRepo, operationsRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `createPropertyWithOwner without owner or new owner name shows error and resets submitting`() = runTest {
        var successCalled = false
        viewModel.createPropertyWithOwner(
            orgId = "org-1",
            name = "Tower A",
            type = PropertyType.BUILDING,
            city = "Damascus",
            address = "Main St",
            existingOwnerId = null,
            newOwnerName = "   ",
            newOwnerPhone = "+963999111222",
            onSuccess = { successCalled = true }
        )
        advanceUntilIdle()

        assertFalse(successCalled)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.properties.isEmpty())
    }

    @Test
    fun `createPropertyWithOwner with existing owner does not create duplicate owner`() = runTest {
        propertyRepo.addOwner(
            Owner(
                id = "owner-1",
                organizationId = "org-1",
                fullName = "Existing Owner",
                nationalId = "12345",
                phone = "+963999000111",
                email = "",
                notes = ""
            )
        )

        var successCalled = false
        viewModel.createPropertyWithOwner(
            orgId = "org-1",
            name = "Tower B",
            type = PropertyType.BUILDING,
            city = "Damascus",
            address = "West St",
            existingOwnerId = "owner-1",
            newOwnerName = "Should Be Ignored",
            newOwnerPhone = "+963999999999",
            onSuccess = { successCalled = true }
        )
        advanceUntilIdle()

        assertTrue(successCalled)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals(1, viewModel.uiState.value.owners.size)
        assertEquals("owner-1", viewModel.uiState.value.owners.first().id)
        assertEquals(1, viewModel.uiState.value.properties.size)
        assertEquals("owner-1", viewModel.uiState.value.properties.first().ownerId)
    }

    @Test
    fun `updateUnitOperationalStatus with active lease error maps to maintenance_blocked_occupied`() = runTest {
        val prop = Property(
            id = "prop-1",
            organizationId = "org-1",
            ownerId = "owner-1",
            ownerName = "Owner",
            name = "Tower A",
            propertyType = PropertyType.BUILDING,
            address = "Main St",
            city = "Damascus",
            notes = ""
        )
        val unit = UnitItem(
            id = "unit-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Tower A",
            unitNumber = "101",
            unitType = UnitType.RESIDENTIAL,
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            defaultRentAmount = BigDecimal("500"),
            operationalStatus = UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = UnitOccupancyStatus.OCCUPIED
        )
        propertyRepo.addProperty(prop)
        propertyRepo.addUnit(unit)
        propertyRepo.setShouldFail(true, "UNIT_HAS_ACTIVE_LEASE: unit has an active lease")

        var successCalled = false
        viewModel.updateUnitOperationalStatus(
            orgId = "org-1",
            propertyId = "prop-1",
            unitId = "unit-1",
            status = UnitOperationalStatus.UNDER_MAINTENANCE,
            onSuccess = { successCalled = true }
        )
        advanceUntilIdle()

        assertFalse(successCalled)
        assertEquals(
            UiText.Res(R.string.maintenance_blocked_occupied),
            viewModel.uiState.value.errorMessage
        )
    }

    @Test
    fun `resolveMaintenanceRequestsForUnit resolves only OPEN and IN_PROGRESS requests for target unit`() = runTest {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        operationsRepo.addMaintenanceRequest(
            MaintenanceRequest("m-open-u1", "org-1", "u-1", "101", "Tower A", null, null, "Leak", "", MaintenancePriority.HIGH, MaintenanceStatus.OPEN, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )
        operationsRepo.addMaintenanceRequest(
            MaintenanceRequest("m-prog-u1", "org-1", "u-1", "101", "Tower A", null, null, "Door", "", MaintenancePriority.MEDIUM, MaintenanceStatus.IN_PROGRESS, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )
        operationsRepo.addMaintenanceRequest(
            MaintenanceRequest("m-res-u1", "org-1", "u-1", "101", "Tower A", null, null, "Done", "", MaintenancePriority.LOW, MaintenanceStatus.RESOLVED, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )
        operationsRepo.addMaintenanceRequest(
            MaintenanceRequest("m-open-u2", "org-1", "u-2", "102", "Tower A", null, null, "Other unit", "", MaintenancePriority.HIGH, MaintenanceStatus.OPEN, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )

        var successCalled = false
        viewModel.resolveMaintenanceRequestsForUnit("org-1", "u-1") { successCalled = true }
        advanceUntilIdle()

        assertTrue(successCalled)
        val byId = (operationsRepo.getMaintenanceRequests("org-1") as com.proestate.app.core.util.AppResult.Success)
            .data.associateBy { it.id }
        assertEquals(MaintenanceStatus.RESOLVED, byId.getValue("m-open-u1").status)
        assertEquals(MaintenanceStatus.RESOLVED, byId.getValue("m-prog-u1").status)
        assertEquals(MaintenanceStatus.RESOLVED, byId.getValue("m-res-u1").status)
        assertEquals(MaintenanceStatus.OPEN, byId.getValue("m-open-u2").status)
    }
}
