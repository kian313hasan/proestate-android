package com.proestate.app.ui

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.AppNotification
import com.proestate.app.domain.model.AuditAction
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.repository.LeaseRepository
import com.proestate.app.domain.repository.OperationsRepository
import com.proestate.app.test.FakeAuthRepository
import com.proestate.app.test.FakeLeaseRepository
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.test.FakePreferencesRepository
import com.proestate.app.test.FakePropertyRepository
import com.proestate.app.ui.screens.auth.AuthViewModel
import com.proestate.app.ui.screens.leases.LeaseViewModel
import com.proestate.app.ui.screens.maintenance.MaintenanceViewModel
import com.proestate.app.ui.screens.notifications.NotificationsViewModel
import com.proestate.app.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTenantIsolationTest {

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
    fun `lease loadData and loadInstallments cancel on clearState preventing stale bleed`() = runTest {
        val leasesGate = CompletableDeferred<AppResult<List<Lease>>>()
        val instGate = CompletableDeferred<AppResult<List<RentInstallment>>>()
        val leaseRepo = object : LeaseRepository by FakeLeaseRepository() {
            override suspend fun getLeases(organizationId: String): AppResult<List<Lease>> = leasesGate.await()
            override suspend fun getInstallmentsByLease(
                organizationId: String,
                leaseId: String
            ): AppResult<List<RentInstallment>> = instGate.await()
        }
        val vm = LeaseViewModel(leaseRepo, FakePropertyRepository())

        vm.loadData("org-a")
        vm.loadInstallments("org-a", "lease-a")
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.isInstallmentsLoading)

        vm.clearState()
        leasesGate.complete(
            AppResult.Success(
                listOf(
                    Lease(
                        id = "lease-a",
                        organizationId = "org-a",
                        unitId = "u-1",
                        unitNumber = "101",
                        propertyName = "Tower A",
                        tenantId = "t-1",
                        tenantName = "Tenant A",
                        leaseNumber = "L-A",
                        startDate = LocalDate.of(2026, 1, 1),
                        endDate = LocalDate.of(2027, 1, 1),
                        effectiveEndDate = LocalDate.of(2027, 1, 1),
                        totalContractAmount = BigDecimal("12000"),
                        securityDeposit = BigDecimal("1000"),
                        currencyCode = "USD",
                        paymentFrequency = PaymentFrequency.MONTHLY,
                        status = LeaseStatus.ACTIVE
                    )
                )
            )
        )
        instGate.complete(
            AppResult.Success(
                listOf(
                    RentInstallment(
                        id = "inst-a",
                        organizationId = "org-a",
                        leaseId = "lease-a",
                        leaseNumber = "L-A",
                        installmentNumber = 1,
                        dueDate = LocalDate.of(2026, 2, 1),
                        amountDue = BigDecimal("1000"),
                        amountPaid = BigDecimal.ZERO,
                        currencyCode = "USD",
                        status = InstallmentStatus.UNPAID
                    )
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.leases.isEmpty())
        assertTrue(vm.uiState.value.installments.isEmpty())
        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isInstallmentsLoading)
    }

    @Test
    fun `maintenance loadRequests cancels on clearState and clears currentOrgId`() = runTest {
        val gate = CompletableDeferred<AppResult<List<MaintenanceRequest>>>()
        var createCalls = 0
        val delegate = FakeOperationsRepository()
        val opsRepo = object : OperationsRepository by delegate {
            override suspend fun getMaintenanceRequests(orgId: String): AppResult<List<MaintenanceRequest>> =
                gate.await()

            override suspend fun createMaintenanceRequest(
                orgId: String,
                unitId: String,
                tenantId: String?,
                title: String,
                description: String,
                priority: MaintenancePriority
            ): AppResult<Unit> {
                createCalls++
                return delegate.createMaintenanceRequest(orgId, unitId, tenantId, title, description, priority)
            }
        }
        val vm = MaintenanceViewModel(opsRepo, FakePropertyRepository())

        vm.loadRequests("org-a")
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)

        vm.clearState()
        gate.complete(
            AppResult.Success(
                listOf(
                    MaintenanceRequest(
                        id = "m-a",
                        organizationId = "org-a",
                        unitId = "u-1",
                        unitNumber = "101",
                        propertyName = "Tower A",
                        tenantId = null,
                        tenantName = null,
                        title = "Leaked org-a ticket",
                        description = "",
                        priority = MaintenancePriority.HIGH,
                        status = MaintenanceStatus.OPEN,
                        assignedTo = null,
                        estimatedCost = BigDecimal.ZERO,
                        actualCost = BigDecimal.ZERO,
                        createdAt = Instant.parse("2026-11-01T10:00:00Z")
                    )
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.requests.isEmpty())
        assertTrue(vm.uiState.value.filteredRequests.isEmpty())
        assertFalse(vm.uiState.value.isLoading)

        // currentOrgId was cleared, so createRequest must be a safe no-op
        vm.createRequest("u-1", null, "Title", "Desc", MaintenancePriority.LOW) {}
        advanceUntilIdle()
        assertEquals(0, createCalls)
    }

    @Test
    fun `notifications loadNotifications cancels on clearState preventing stale bleed`() = runTest {
        val gate = CompletableDeferred<AppResult<List<AppNotification>>>()
        val opsRepo = object : OperationsRepository by FakeOperationsRepository() {
            override suspend fun getNotifications(orgId: String): AppResult<List<AppNotification>> =
                gate.await()
        }
        val vm = NotificationsViewModel(opsRepo)

        vm.loadNotifications("org-a")
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)

        vm.clearState()
        gate.complete(
            AppResult.Success(
                listOf(
                    AppNotification(
                        id = "n-a",
                        organizationId = "org-a",
                        userId = "user-1",
                        title = "Org A Due",
                        body = "Body",
                        notificationType = "INSTALLMENT_DUE",
                        referenceId = "inst-1",
                        dedupKey = "dedup-a",
                        isRead = false,
                        createdAt = Instant.parse("2026-11-01T10:00:00Z")
                    )
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.notifications.isEmpty())
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `settings loadAuditLogs cancels on clearState preventing stale bleed`() = runTest {
        val gate = CompletableDeferred<AppResult<List<AuditLogItem>>>()
        val opsRepo = object : OperationsRepository by FakeOperationsRepository() {
            override suspend fun getAuditLogs(orgId: String): AppResult<List<AuditLogItem>> =
                gate.await()
        }
        val vm = SettingsViewModel(opsRepo)

        vm.loadAuditLogs("org-a")
        runCurrent()
        assertTrue(vm.uiState.value.isAuditLogsLoading)

        vm.clearState()
        gate.complete(
            AppResult.Success(
                listOf(
                    AuditLogItem(
                        id = "a-a",
                        organizationId = "org-a",
                        actorUserId = "u-1",
                        actorName = "Admin A",
                        action = AuditAction.INSERT,
                        tableName = "payments",
                        recordId = "p-1",
                        details = "#REC-A",
                        createdAt = Instant.parse("2026-11-01T10:00:00Z")
                    )
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.auditLogs.isEmpty())
        assertFalse(vm.uiState.value.isAuditLogsLoading)
    }

    @Test
    fun `auth clearActiveOrganization clears persisted prefs and signOut clears session state`() = runTest {
        val authRepo = FakeAuthRepository().apply {
            setLoggedIn(true)
            setCurrentUserId("user-1")
            addOrganization(
                OrganizationMembership(
                    id = "mem-1",
                    organizationId = "org-1",
                    organizationName = "Org One",
                    defaultCurrency = "EUR",
                    userId = "user-1",
                    role = UserRole.ORG_ADMIN,
                    isActive = true
                )
            )
        }
        val prefsRepo = FakePreferencesRepository()
        val vm = AuthViewModel(authRepo, prefsRepo)
        advanceUntilIdle()

        val org = vm.uiState.value.organizations.single()
        vm.selectOrganization(org)
        advanceUntilIdle()
        assertEquals("org-1", prefsRepo.activeOrganizationId.first())
        assertEquals("Org One", prefsRepo.activeOrganizationName.first())
        assertEquals(UserRole.ORG_ADMIN, prefsRepo.activeUserRole.first())

        vm.clearActiveOrganization()
        advanceUntilIdle()
        assertNull(prefsRepo.activeOrganizationId.first())
        assertNull(prefsRepo.activeOrganizationName.first())
        assertNull(prefsRepo.activeUserRole.first())
        assertNull(vm.uiState.value.activeOrganizationId)
        assertNull(vm.uiState.value.activeOrganizationName)
        assertNull(vm.uiState.value.activeUserRole)
        assertEquals(1, vm.uiState.value.organizations.size)

        vm.selectOrganization(org)
        advanceUntilIdle()
        vm.signOut()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoggedIn)
        assertNull(vm.uiState.value.activeOrganizationId)
        assertNull(vm.uiState.value.activeUserRole)
        assertTrue(vm.uiState.value.organizations.isEmpty())
    }
}
