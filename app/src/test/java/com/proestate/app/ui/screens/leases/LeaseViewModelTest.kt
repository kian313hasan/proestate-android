package com.proestate.app.ui.screens.leases

import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.test.FakeLeaseRepository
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class LeaseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var leaseRepo: FakeLeaseRepository
    private lateinit var propertyRepo: FakePropertyRepository
    private lateinit var viewModel: LeaseViewModel

    @Before
    fun setup() {
        leaseRepo = FakeLeaseRepository()
        propertyRepo = FakePropertyRepository()
        viewModel = LeaseViewModel(leaseRepo, propertyRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isCreatingLease)
        assertFalse(state.isTerminating)
        assertTrue(state.leases.isEmpty())
        assertTrue(state.tenants.isEmpty())
        assertTrue(state.properties.isEmpty())
        assertTrue(state.availableUnits.isEmpty())
        assertNull(state.selectedLease)
        assertTrue(state.installments.isEmpty())
        assertFalse(state.isInstallmentsLoading)
        assertNull(state.errorMessage)
        assertNull(state.successMessage)
        assertNull(state.warningMessage)
    }

    @Test
    fun `loadData success updates all lists`() = runTest {
        val property = Property(
            id = "prop-1",
            organizationId = "org-1",
            ownerId = "owner-1",
            ownerName = "Owner",
            name = "Test Property",
            propertyType = com.proestate.app.domain.model.PropertyType.BUILDING,
            address = "123 St",
            city = "City",
            notes = "",
            totalUnitsCount = 0
        )
        propertyRepo.addProperty(property)

        val tenant = Tenant(
            id = "tenant-1",
            organizationId = "org-1",
            fullName = "Tenant",
            nationalId = "123",
            phone = "+963999999999",
            email = "",
            emergencyContact = ""
        )
        leaseRepo.addTenant(tenant)

        val lease = Lease(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Test Property",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            effectiveEndDate = LocalDate.now().plusYears(1),
            totalContractAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        leaseRepo.addLease(lease)

        viewModel.loadData("org-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.properties.size)
        assertEquals(1, state.tenants.size)
        assertEquals(1, state.leases.size)
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadData failure shows error`() = runTest {
        propertyRepo.setShouldFail(true, "DB error")

        viewModel.loadData("org-1")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadUnitsForProperty filters available units only`() = runTest {
        val unit1 = UnitItem(
            id = "unit-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Property",
            unitNumber = "101",
            unitType = com.proestate.app.domain.model.UnitType.RESIDENTIAL,
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            defaultRentAmount = BigDecimal("1000"),
            operationalStatus = UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = UnitOccupancyStatus.VACANT
        )
        val unit2 = UnitItem(
            id = "unit-2",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Property",
            unitNumber = "102",
            unitType = com.proestate.app.domain.model.UnitType.RESIDENTIAL,
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            defaultRentAmount = BigDecimal("1000"),
            operationalStatus = UnitOperationalStatus.UNDER_MAINTENANCE,
            computedOccupancyStatus = UnitOccupancyStatus.VACANT
        )
        propertyRepo.addUnit(unit1)
        propertyRepo.addUnit(unit2)

        viewModel.loadUnitsForProperty("org-1", "prop-1")
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.availableUnits.size)
        assertEquals("101", viewModel.uiState.value.availableUnits[0].unitNumber)
    }

    @Test
    fun `selectLease loads installments`() = runTest {
        val lease = Lease(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            effectiveEndDate = LocalDate.now().plusYears(1),
            totalContractAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        leaseRepo.addLease(lease)

        val inst = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = com.proestate.app.domain.model.InstallmentStatus.UNPAID
        )
        leaseRepo.addInstallment(inst)

        viewModel.selectLease("org-1", lease)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.installments.size)
        assertEquals("inst-1", viewModel.uiState.value.installments[0].id)
    }

    @Test
    fun `createLeaseWithTenant success shows success message`() = runTest {
        val property = Property(
            id = "prop-1",
            organizationId = "org-1",
            ownerId = "owner-1",
            ownerName = "Owner",
            name = "Test Property",
            propertyType = com.proestate.app.domain.model.PropertyType.BUILDING,
            address = "123 St",
            city = "City",
            notes = "",
            totalUnitsCount = 0
        )
        propertyRepo.addProperty(property)

        val unit = UnitItem(
            id = "unit-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Test Property",
            unitNumber = "101",
            unitType = com.proestate.app.domain.model.UnitType.RESIDENTIAL,
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            defaultRentAmount = BigDecimal("1000"),
            operationalStatus = UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = UnitOccupancyStatus.VACANT
        )
        propertyRepo.addUnit(unit)

        var callbackInvoked = false
        viewModel.createLeaseWithTenant(
            orgId = "org-1",
            unitId = "unit-1",
            existingTenantId = null,
            newTenantName = "New Tenant",
            newTenantPhone = "+963999999999",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            totalAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currency = "USD",
            frequency = PaymentFrequency.MONTHLY,
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_lease_created), viewModel.uiState.value.successMessage)
        assertFalse(viewModel.uiState.value.isCreatingLease)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `createLeaseWithTenant missing tenant name shows error`() = runTest {
        viewModel.createLeaseWithTenant(
            orgId = "org-1",
            unitId = "unit-1",
            existingTenantId = null,
            newTenantName = "",
            newTenantPhone = "+963999999999",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            totalAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currency = "USD",
            frequency = PaymentFrequency.MONTHLY,
            onSuccess = {}
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.err_tenant_required), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `terminateLease success with cancelled installments`() = runTest {
        val lease = Lease(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            effectiveEndDate = LocalDate.now().plusYears(1),
            totalContractAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        leaseRepo.addLease(lease)
        viewModel.selectLease("org-1", lease)

        leaseRepo.setTerminationResult("lease-1", com.proestate.app.domain.model.LeaseTerminationResult(
            cancelledInstallments = 5,
            remainingInstallments = 0
        ))

        var callbackInvoked = false
        viewModel.terminateLease(
            orgId = "org-1",
            leaseId = "lease-1",
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_lease_terminated_cancelled_fmt, listOf(5)), viewModel.uiState.value.successMessage)
        assertNull(viewModel.uiState.value.warningMessage)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `terminateLease partial shows warning`() = runTest {
        val lease = Lease(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            unitNumber = "101",
            propertyName = "Property",
            tenantId = "tenant-1",
            tenantName = "Tenant",
            leaseNumber = "LEASE-001",
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1),
            effectiveEndDate = LocalDate.now().plusYears(1),
            totalContractAmount = BigDecimal("12000"),
            securityDeposit = BigDecimal("1000"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        leaseRepo.addLease(lease)
        viewModel.selectLease("org-1", lease)

        leaseRepo.setTerminationResult("lease-1", com.proestate.app.domain.model.LeaseTerminationResult(
            cancelledInstallments = 0,
            remainingInstallments = 3
        ))

        var callbackInvoked = false
        viewModel.terminateLease(
            orgId = "org-1",
            leaseId = "lease-1",
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_lease_terminated_partial_fmt, listOf(3)), viewModel.uiState.value.warningMessage)
        assertNull(viewModel.uiState.value.successMessage)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `clearMessages clears all messages`() = runTest {
        leaseRepo.setShouldFail(true, "Error")
        viewModel.loadData("org-1")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearMessages()

        assertNull(viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.successMessage)
        assertNull(viewModel.uiState.value.warningMessage)
    }
}
