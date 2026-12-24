package com.proestate.app.ui

import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.domain.model.AuditAction
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.repository.AuthRepository
import com.proestate.app.domain.repository.FinanceRepository
import com.proestate.app.domain.repository.OperationsRepository
import com.proestate.app.test.FakeAuthRepository
import com.proestate.app.test.FakeDashboardRepository
import com.proestate.app.test.FakeFinanceRepository
import com.proestate.app.test.FakeLeaseRepository
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.test.FakePreferencesRepository
import com.proestate.app.test.FakePropertyRepository
import com.proestate.app.ui.screens.auth.AuthViewModel
import com.proestate.app.ui.screens.dashboard.DashboardViewModel
import com.proestate.app.ui.screens.finance.FinanceViewModel
import com.proestate.app.ui.screens.leases.LeaseViewModel
import com.proestate.app.ui.screens.maintenance.MaintenanceViewModel
import com.proestate.app.ui.screens.notifications.NotificationsViewModel
import com.proestate.app.ui.screens.properties.PropertyViewModel
import com.proestate.app.ui.screens.settings.SettingsViewModel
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
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelStateAndPermissionsTest {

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
    fun rolePermissions_matchDatabaseRlsPolicies() {
        // canToggleUnitStatus: ORG_ADMIN & PROPERTY_MANAGER only (NOT MAINTENANCE_STAFF)
        assertTrue(RolePermissions.canToggleUnitStatus(UserRole.ORG_ADMIN))
        assertTrue(RolePermissions.canToggleUnitStatus(UserRole.PROPERTY_MANAGER))
        assertFalse(RolePermissions.canToggleUnitStatus(UserRole.MAINTENANCE_STAFF))
        assertFalse(RolePermissions.canToggleUnitStatus(UserRole.ACCOUNTANT))
        assertFalse(RolePermissions.canToggleUnitStatus(UserRole.READ_ONLY))
        assertFalse(RolePermissions.canToggleUnitStatus(null))

        // Finance writes: ORG_ADMIN & ACCOUNTANT only (NOT PROPERTY_MANAGER)
        for (check in listOf(
            RolePermissions::canRecordPayment,
            RolePermissions::canRecordExpense,
            RolePermissions::canVoidPayment
        )) {
            assertTrue(check(UserRole.ORG_ADMIN))
            assertTrue(check(UserRole.ACCOUNTANT))
            assertFalse(check(UserRole.PROPERTY_MANAGER))
            assertFalse(check(UserRole.MAINTENANCE_STAFF))
            assertFalse(check(UserRole.READ_ONLY))
            assertFalse(check(null))
        }

        // Financial reports: any authenticated member
        for (role in UserRole.entries) {
            assertTrue(RolePermissions.canViewFinancialReports(role))
        }
        assertFalse(RolePermissions.canViewFinancialReports(null))

        // Audit logs: ORG_ADMIN & READ_ONLY
        assertTrue(RolePermissions.canViewAuditLogs(UserRole.ORG_ADMIN))
        assertTrue(RolePermissions.canViewAuditLogs(UserRole.READ_ONLY))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.PROPERTY_MANAGER))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.ACCOUNTANT))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.MAINTENANCE_STAFF))
        assertFalse(RolePermissions.canViewAuditLogs(null))
    }

    @Test
    fun leaseUiStatus_marksPastActiveLeaseExpired() {
        val base = Lease(
            id = "l-1",
            organizationId = "org-1",
            unitId = "u-1",
            unitNumber = "101",
            propertyName = "Tower A",
            tenantId = "t-1",
            tenantName = "Tenant",
            leaseNumber = "L-100",
            startDate = LocalDate.now().minusMonths(6),
            endDate = LocalDate.now().minusDays(1),
            effectiveEndDate = LocalDate.now().minusDays(1),
            totalContractAmount = BigDecimal("1200"),
            securityDeposit = BigDecimal("100"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        assertEquals(LeaseStatus.EXPIRED, base.uiStatus)
        assertEquals(LeaseStatus.ACTIVE, base.copy(effectiveEndDate = LocalDate.now().plusDays(1)).uiStatus)
        assertEquals(LeaseStatus.TERMINATED, base.copy(status = LeaseStatus.TERMINATED).uiStatus)
    }

    @Test
    fun authViewModel_checkSessionAwaitsInitAndClearsFlag() = runTest {
        var initAwaited = false
        val delegate = FakeAuthRepository().apply {
            setLoggedIn(true)
            setCurrentUserId("u-1")
        }
        val spyAuth = object : AuthRepository by delegate {
            override suspend fun awaitSessionInitialization() {
                initAwaited = true
            }
        }
        val vm = AuthViewModel(spyAuth, FakePreferencesRepository())
        assertTrue(vm.uiState.value.isInitializing)

        advanceUntilIdle()
        assertTrue(initAwaited)
        assertFalse(vm.uiState.value.isInitializing)
        assertTrue(vm.uiState.value.isLoggedIn)

        vm.signOut()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isInitializing)
        assertFalse(vm.uiState.value.isLoggedIn)
    }

    @Test
    fun maintenanceViewModel_combinesStatusAndPriorityFiltersAndClearsState() = runTest {
        val ops = FakeOperationsRepository()
        val now = Instant.now()
        ops.addMaintenanceRequest(
            MaintenanceRequest("m-1", "org-1", "u-1", "101", "P1", null, null, "A", "", MaintenancePriority.HIGH, MaintenanceStatus.OPEN, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )
        ops.addMaintenanceRequest(
            MaintenanceRequest("m-2", "org-1", "u-2", "102", "P1", null, null, "B", "", MaintenancePriority.LOW, MaintenanceStatus.OPEN, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )
        ops.addMaintenanceRequest(
            MaintenanceRequest("m-3", "org-1", "u-3", "103", "P1", null, null, "C", "", MaintenancePriority.HIGH, MaintenanceStatus.RESOLVED, null, BigDecimal.ZERO, BigDecimal.ZERO, now)
        )

        val vm = MaintenanceViewModel(ops, FakePropertyRepository())
        vm.loadRequests("org-1")
        advanceUntilIdle()

        vm.filterByStatus(MaintenanceStatus.OPEN)
        assertEquals(2, vm.uiState.value.filteredRequests.size)

        vm.filterByPriority(MaintenancePriority.HIGH)
        assertEquals(1, vm.uiState.value.filteredRequests.size)
        assertEquals("m-1", vm.uiState.value.filteredRequests.first().id)

        vm.filterByStatus(null)
        assertEquals(2, vm.uiState.value.filteredRequests.size)

        vm.clearState()
        assertTrue(vm.uiState.value.requests.isEmpty())
        assertTrue(vm.uiState.value.filteredRequests.isEmpty())
        assertNull(vm.uiState.value.selectedStatus)
        assertNull(vm.uiState.value.selectedPriority)
    }

    @Test
    fun featureViewModels_clearStateResetsCachedData() = runTest {
        val dashVm = DashboardViewModel(FakeDashboardRepository().apply {
            setSummary(DashboardSummary(totalProperties = 3, totalUnits = 10))
        })
        dashVm.loadDashboard("org-1")
        advanceUntilIdle()
        assertEquals(10, dashVm.uiState.value.summary.totalUnits)
        dashVm.clearState()
        assertEquals(0, dashVm.uiState.value.summary.totalUnits)

        val owner = com.proestate.app.domain.model.Owner(
            id = "o-1",
            organizationId = "org-1",
            fullName = "Owner One",
            nationalId = "123",
            phone = "+963999000111",
            email = "",
            notes = ""
        )
        val prop = com.proestate.app.domain.model.Property(
            id = "p-1",
            organizationId = "org-1",
            ownerId = "o-1",
            ownerName = "Owner One",
            name = "Tower A",
            propertyType = PropertyType.BUILDING,
            address = "Main St",
            city = "Damascus",
            notes = ""
        )
        val unit = com.proestate.app.domain.model.UnitItem(
            id = "u-1",
            organizationId = "org-1",
            propertyId = "p-1",
            propertyName = "Tower A",
            unitNumber = "101",
            unitType = UnitType.RESIDENTIAL,
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 95.0,
            defaultRentAmount = BigDecimal("500"),
            operationalStatus = UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = com.proestate.app.domain.model.UnitOccupancyStatus.VACANT
        )
        val propRepo = FakePropertyRepository().apply {
            addOwner(owner)
            addProperty(prop)
            addUnit(unit)
        }
        val opsRepo = FakeOperationsRepository()
        val propVm = PropertyViewModel(propRepo, opsRepo)
        propVm.loadData("org-1")
        propVm.selectProperty("org-1", prop)
        advanceUntilIdle()
        assertEquals(1, propVm.uiState.value.properties.size)
        assertEquals(1, propVm.uiState.value.owners.size)
        assertNotNull(propVm.uiState.value.selectedProperty)
        assertEquals(1, propVm.uiState.value.units.size)
        propVm.clearState()
        assertTrue(propVm.uiState.value.properties.isEmpty())
        assertTrue(propVm.uiState.value.owners.isEmpty())
        assertNull(propVm.uiState.value.selectedProperty)
        assertTrue(propVm.uiState.value.units.isEmpty())

        val tenant = com.proestate.app.domain.model.Tenant(
            id = "t-1",
            organizationId = "org-1",
            fullName = "Tenant One",
            nationalId = "456",
            phone = "+963999000222",
            email = "",
            emergencyContact = ""
        )
        val lease = Lease(
            id = "l-1",
            organizationId = "org-1",
            unitId = "u-1",
            unitNumber = "101",
            propertyName = "Tower A",
            tenantId = "t-1",
            tenantName = "Tenant One",
            leaseNumber = "L-100",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2027, 1, 1),
            effectiveEndDate = LocalDate.of(2027, 1, 1),
            totalContractAmount = BigDecimal("6000"),
            securityDeposit = BigDecimal("500"),
            currencyCode = "USD",
            paymentFrequency = PaymentFrequency.MONTHLY,
            status = LeaseStatus.ACTIVE
        )
        val inst = RentInstallment(
            id = "i-1",
            organizationId = "org-1",
            leaseId = "l-1",
            leaseNumber = "L-100",
            installmentNumber = 1,
            dueDate = LocalDate.now().plusDays(10),
            amountDue = BigDecimal("500"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        val leaseRepo = FakeLeaseRepository().apply {
            addTenant(tenant)
            addLease(lease)
            addInstallment(inst)
        }
        val leaseVm = LeaseViewModel(leaseRepo, propRepo)
        leaseVm.loadData("org-1")
        leaseVm.selectLease("org-1", lease)
        advanceUntilIdle()
        assertEquals(1, leaseVm.uiState.value.leases.size)
        assertEquals(1, leaseVm.uiState.value.tenants.size)
        assertEquals(1, leaseVm.uiState.value.properties.size)
        assertNotNull(leaseVm.uiState.value.selectedLease)
        assertEquals(1, leaseVm.uiState.value.installments.size)
        leaseVm.clearState()
        assertTrue(leaseVm.uiState.value.leases.isEmpty())
        assertTrue(leaseVm.uiState.value.tenants.isEmpty())
        assertTrue(leaseVm.uiState.value.properties.isEmpty())
        assertNull(leaseVm.uiState.value.selectedLease)
        assertTrue(leaseVm.uiState.value.installments.isEmpty())

        val finRepo = FakeFinanceRepository().apply {
            addPayment(
                PaymentTransaction(
                    id = "pay-1",
                    organizationId = "org-1",
                    leaseId = "l-1",
                    installmentId = "i-1",
                    receiptNumber = "REC-1",
                    amount = BigDecimal("500"),
                    paymentDate = LocalDate.now(),
                    paymentMethod = PaymentMethod.CASH
                )
            )
            addExpense(
                com.proestate.app.domain.model.Expense(
                    id = "exp-1",
                    organizationId = "org-1",
                    propertyId = "p-1",
                    propertyName = "Tower A",
                    unitId = null,
                    unitNumber = "",
                    category = com.proestate.app.domain.model.ExpenseCategory.MAINTENANCE,
                    amount = BigDecimal("100"),
                    expenseDate = LocalDate.now(),
                    description = "Repair"
                )
            )
            addInstallment(inst)
            addUnit(unit)
        }
        val finVm = FinanceViewModel(finRepo, propRepo, leaseRepo)
        finVm.loadData("org-1")
        finVm.loadAllInstallments("org-1", statusFilter = InstallmentStatus.UNPAID)
        advanceUntilIdle()
        assertEquals(1, finVm.uiState.value.payments.size)
        assertEquals(1, finVm.uiState.value.expenses.size)
        assertEquals(1, finVm.uiState.value.pendingInstallments.size)
        assertEquals(1, finVm.uiState.value.allInstallments.size)
        assertEquals(InstallmentStatus.UNPAID, finVm.uiState.value.installmentsStatusFilter)
        finVm.clearState()
        assertTrue(finVm.uiState.value.payments.isEmpty())
        assertTrue(finVm.uiState.value.expenses.isEmpty())
        assertTrue(finVm.uiState.value.pendingInstallments.isEmpty())
        assertTrue(finVm.uiState.value.allInstallments.isEmpty())
        assertNull(finVm.uiState.value.installmentsStatusFilter)

        opsRepo.addNotification(
            com.proestate.app.domain.model.AppNotification(
                id = "n-1",
                organizationId = "org-1",
                userId = "user-1",
                title = "Due soon",
                body = "Installment due",
                notificationType = "INSTALLMENT_DUE",
                referenceId = "i-1",
                dedupKey = "dedup-1",
                isRead = false,
                createdAt = Instant.parse("2026-11-01T10:00:00Z")
            )
        )
        val notifVm = NotificationsViewModel(opsRepo)
        notifVm.loadNotifications("org-1")
        advanceUntilIdle()
        assertEquals(1, notifVm.uiState.value.notifications.size)
        notifVm.clearState()
        assertTrue(notifVm.uiState.value.notifications.isEmpty())

        opsRepo.addMaintenanceRequest(
            MaintenanceRequest("m-1", "org-1", "u-1", "101", "Tower A", null, null, "Pipe", "Leak", MaintenancePriority.HIGH, MaintenanceStatus.OPEN, null, BigDecimal.ZERO, BigDecimal.ZERO, Instant.parse("2026-11-01T10:00:00Z"))
        )
        val maintVm = MaintenanceViewModel(opsRepo, propRepo)
        maintVm.loadRequests("org-1")
        maintVm.filterByStatus(MaintenanceStatus.OPEN)
        advanceUntilIdle()
        assertEquals(1, maintVm.uiState.value.requests.size)
        assertEquals(MaintenanceStatus.OPEN, maintVm.uiState.value.selectedStatus)
        maintVm.clearState()
        assertTrue(maintVm.uiState.value.requests.isEmpty())
        assertTrue(maintVm.uiState.value.filteredRequests.isEmpty())
        assertNull(maintVm.uiState.value.selectedStatus)

        opsRepo.addAuditLog(
            AuditLogItem(
                id = "a-1",
                organizationId = "org-1",
                actorUserId = "user-1",
                actorName = "Admin",
                action = AuditAction.INSERT,
                tableName = "payments",
                recordId = "pay-1",
                details = "#REC-1",
                createdAt = Instant.parse("2026-11-01T10:15:00Z")
            )
        )
        val settingsVm = SettingsViewModel(opsRepo)
        settingsVm.loadAuditLogs("org-1")
        advanceUntilIdle()
        assertEquals(1, settingsVm.uiState.value.auditLogs.size)
        settingsVm.clearState()
        assertTrue(settingsVm.uiState.value.auditLogs.isEmpty())
        assertNull(settingsVm.uiState.value.auditLogsError)
    }

    @Test
    fun settingsViewModel_loadsAuditLogsAndHandlesErrorAndClearState() = runTest {
        val sampleLog = AuditLogItem(
            id = "a-1",
            organizationId = "org-1",
            actorUserId = "u-1",
            actorName = "Admin",
            action = AuditAction.VOID,
            tableName = "payments",
            recordId = "p-1",
            details = "#REC-1 • POSTED → VOIDED",
            createdAt = Instant.parse("2026-11-01T10:15:00Z")
        )
        var shouldFail = false
        val delegate = FakeOperationsRepository()
        val auditRepo = object : OperationsRepository by delegate {
            override suspend fun getAuditLogs(orgId: String): AppResult<List<AuditLogItem>> =
                if (shouldFail) AppResult.Error("PERMISSION_DENIED") else AppResult.Success(listOf(sampleLog))
        }

        val vm = SettingsViewModel(auditRepo)
        vm.loadAuditLogs("org-1")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.auditLogs.size)
        assertNull(vm.uiState.value.auditLogsError)

        shouldFail = true
        vm.loadAuditLogs("org-1")
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.auditLogsError)

        vm.clearState()
        assertTrue(vm.uiState.value.auditLogs.isEmpty())
        assertNull(vm.uiState.value.auditLogsError)
    }

    @Test
    fun dateFormatter_formatsInstantsWithLatinDigitsUnderRtlLocales() {
        val original = Locale.getDefault()
        try {
            val sample = Instant.parse("2026-11-05T09:15:00Z")
            for (tag in listOf("ar", "fa")) {
                Locale.setDefault(Locale.forLanguageTag(tag))
                val formattedDate = DateFormatter.formatInstantDate(sample)
                val formattedDateTime = DateFormatter.formatInstant(sample)
                assertTrue("Expected Latin digits for $tag: $formattedDate", formattedDate.all { it in '0'..'9' || it == '/' })
                assertTrue("Expected Latin digits for $tag: $formattedDateTime", formattedDateTime.all { it in '0'..'9' || it == '/' || it == ':' || it == ' ' })
            }
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun propertyViewModel_callbacksRunOnlyOnSuccess() = runTest {
        val propRepo = FakePropertyRepository()
        val opsRepo = FakeOperationsRepository()
        val vm = PropertyViewModel(propRepo, opsRepo)

        var propCreatedCount = 0
        var unitCreatedCount = 0
        var statusUpdatedCount = 0

        vm.createPropertyWithOwner(
            orgId = "org-1",
            name = "Tower 1",
            type = PropertyType.BUILDING,
            city = "Damascus",
            address = "Main St",
            existingOwnerId = null,
            newOwnerName = "Owner One",
            newOwnerPhone = "0999999999",
            onSuccess = { propCreatedCount++ }
        )
        advanceUntilIdle()
        assertEquals(1, propCreatedCount)

        val propId = vm.uiState.value.properties.first().id
        vm.createUnit(
            orgId = "org-1",
            propertyId = propId,
            unitNumber = "101",
            unitType = UnitType.RESIDENTIAL,
            floor = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 95.5,
            rentAmount = BigDecimal("500"),
            onSuccess = { unitCreatedCount++ }
        )
        advanceUntilIdle()
        assertEquals(1, unitCreatedCount)

        val unitId = vm.uiState.value.units.first().id
        vm.updateUnitOperationalStatus(
            orgId = "org-1",
            propertyId = propId,
            unitId = unitId,
            status = UnitOperationalStatus.UNDER_MAINTENANCE,
            onSuccess = { statusUpdatedCount++ }
        )
        advanceUntilIdle()
        assertEquals(1, statusUpdatedCount)

        // Failure case: callback must NOT fire
        propRepo.setShouldFail(true, "boom")
        vm.createUnit(
            orgId = "org-1",
            propertyId = propId,
            unitNumber = "102",
            unitType = UnitType.RESIDENTIAL,
            floor = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            rentAmount = BigDecimal("500"),
            onSuccess = { unitCreatedCount++ }
        )
        advanceUntilIdle()
        assertEquals(1, unitCreatedCount)
    }

    @Test
    fun financeViewModel_voidPaymentRefreshesLoadedAllInstallments() = runTest {
        val fakeFinance = FakeFinanceRepository().apply {
            addPayment(
                PaymentTransaction(
                    id = "pay-1",
                    organizationId = "org-1",
                    leaseId = "lease-1",
                    installmentId = "inst-1",
                    receiptNumber = "REC-1",
                    amount = BigDecimal("500"),
                    paymentDate = LocalDate.now(),
                    paymentMethod = PaymentMethod.CASH,
                    status = "POSTED"
                )
            )
        }
        var allInstallmentsCalls = 0
        val spyFinance = object : FinanceRepository by fakeFinance {
            override suspend fun getAllInstallments(
                organizationId: String,
                statusFilter: InstallmentStatus?,
                propertyIdFilter: String?,
                leaseIdFilter: String?
            ): AppResult<List<RentInstallment>> {
                allInstallmentsCalls++
                return AppResult.Success(
                    listOf(
                        RentInstallment(
                            id = "inst-1",
                            organizationId = organizationId,
                            leaseId = "lease-1",
                            leaseNumber = "L-1",
                            installmentNumber = 1,
                            dueDate = LocalDate.now(),
                            amountDue = BigDecimal("500"),
                            amountPaid = BigDecimal.ZERO,
                            currencyCode = "USD",
                            status = InstallmentStatus.UNPAID
                        )
                    )
                )
            }
        }
        val vm = FinanceViewModel(spyFinance, FakePropertyRepository(), FakeLeaseRepository())
        vm.loadAllInstallments("org-1")
        advanceUntilIdle()
        assertEquals(1, allInstallmentsCalls)

        var voidDone = false
        vm.voidPayment("org-1", "pay-1", "Mistake") { voidDone = true }
        advanceUntilIdle()
        assertTrue(voidDone)
        assertEquals(2, allInstallmentsCalls)
    }
}
