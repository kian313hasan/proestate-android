package com.proestate.app.ui

import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseTerminationResult
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.repository.DashboardRepository
import com.proestate.app.domain.repository.FinanceRepository
import com.proestate.app.domain.repository.LeaseRepository
import com.proestate.app.domain.repository.PropertyRepository
import com.proestate.app.test.FakeOperationsRepository
import com.proestate.app.ui.screens.dashboard.DashboardViewModel
import com.proestate.app.ui.screens.finance.FinanceViewModel
import com.proestate.app.ui.screens.properties.PropertyViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class ConcurrencyCancellationAndFormatterCacheTest {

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
    fun `dashboard clearState cancels in-flight load preventing stale tenant bleed`() = runTest {
        val gate = CompletableDeferred<AppResult<DashboardSummary>>()
        val vm = DashboardViewModel(object : DashboardRepository {
            override suspend fun getDashboardSummary(organizationId: String): AppResult<DashboardSummary> =
                gate.await()
        })

        vm.loadDashboard("org-a")
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)

        vm.clearState()
        gate.complete(AppResult.Success(DashboardSummary(totalProperties = 99)))
        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.summary.totalProperties)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `dashboard reload cancels older slower org request`() = runTest {
        val orgAGate = CompletableDeferred<AppResult<DashboardSummary>>()
        val orgBGate = CompletableDeferred<AppResult<DashboardSummary>>()
        val vm = DashboardViewModel(object : DashboardRepository {
            override suspend fun getDashboardSummary(organizationId: String): AppResult<DashboardSummary> =
                if (organizationId == "org-a") orgAGate.await() else orgBGate.await()
        })

        vm.loadDashboard("org-a")
        runCurrent()
        vm.loadDashboard("org-b")
        runCurrent()

        orgBGate.complete(AppResult.Success(DashboardSummary(totalProperties = 2)))
        advanceUntilIdle()
        orgAGate.complete(AppResult.Success(DashboardSummary(totalProperties = 99)))
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.summary.totalProperties)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `property loadData runs concurrently and cancels on clearState`() = runTest {
        val propsStarted = CompletableDeferred<Unit>()
        val ownersStarted = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val property = Property(
            id = "p-1",
            organizationId = "org-a",
            ownerId = "o-1",
            ownerName = "Owner",
            name = "Tower",
            propertyType = PropertyType.BUILDING,
            address = "Street 1",
            city = "City",
            notes = ""
        )
        val owner = Owner(
            id = "o-1",
            organizationId = "org-a",
            fullName = "Owner",
            nationalId = "1",
            phone = "123",
            email = "",
            notes = ""
        )

        val repo = object : PropertyRepository {
            override suspend fun getProperties(organizationId: String): AppResult<List<Property>> {
                propsStarted.complete(Unit)
                ownersStarted.await()
                release.await()
                return AppResult.Success(listOf(property))
            }

            override suspend fun getOwners(organizationId: String): AppResult<List<Owner>> {
                ownersStarted.complete(Unit)
                propsStarted.await()
                release.await()
                return AppResult.Success(listOf(owner))
            }

            override suspend fun createOwner(organizationId: String, fullName: String, phone: String, nationalId: String) =
                error("Unused")
            override suspend fun createProperty(organizationId: String, ownerId: String, name: String, type: PropertyType, address: String, city: String) =
                error("Unused")
            override suspend fun updateProperty(propertyId: String, name: String, type: PropertyType, address: String, city: String) =
                error("Unused")
            override suspend fun getUnitsByProperty(organizationId: String, propertyId: String) =
                error("Unused")
            override suspend fun createUnit(organizationId: String, propertyId: String, unitNumber: String, unitType: UnitType, floor: Int, bedrooms: Int, bathrooms: Int, areaSqm: Double, rentAmount: BigDecimal) =
                error("Unused")
            override suspend fun updateUnit(unitId: String, unitNumber: String, unitType: UnitType, floor: Int, bedrooms: Int, bathrooms: Int, areaSqm: Double, rentAmount: BigDecimal) =
                error("Unused")
            override suspend fun updateUnitOperationalStatus(organizationId: String, unitId: String, status: UnitOperationalStatus) =
                error("Unused")
            override suspend fun updateOwner(organizationId: String, ownerId: String, fullName: String, phone: String, nationalId: String) =
                error("Unused")
        }

        val vm = PropertyViewModel(repo, FakeOperationsRepository())
        vm.loadData("org-a")
        runCurrent()
        assertTrue(propsStarted.isCompleted)
        assertTrue(ownersStarted.isCompleted)

        // Cancel via clearState before release
        vm.clearState()
        release.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.properties.isEmpty())
        assertTrue(vm.uiState.value.owners.isEmpty())
    }

    @Test
    fun `finance clearState cancels in-flight loadData`() = runTest {
        val gate = CompletableDeferred<AppResult<List<PaymentTransaction>>>()
        val financeRepo = object : FinanceRepository {
            override suspend fun getPayments(organizationId: String): AppResult<List<PaymentTransaction>> = gate.await()
            override suspend fun getExpenses(organizationId: String): AppResult<List<Expense>> = AppResult.Success(emptyList())
            override suspend fun getPendingInstallments(organizationId: String): AppResult<List<RentInstallment>> = AppResult.Success(emptyList())
            override suspend fun getAllInstallments(organizationId: String, statusFilter: InstallmentStatus?, propertyIdFilter: String?, leaseIdFilter: String?) = AppResult.Success(emptyList<RentInstallment>())
            override suspend fun getUnits(organizationId: String): AppResult<List<UnitItem>> = AppResult.Success(emptyList())
            override suspend fun recordRentPayment(organizationId: String, leaseId: String, installmentId: String, receiptNumber: String, amount: BigDecimal, paymentDate: LocalDate, paymentMethod: PaymentMethod, notes: String) = AppResult.Success(Unit)
            override suspend fun recordExpense(organizationId: String, propertyId: String?, unitId: String?, category: ExpenseCategory, amount: BigDecimal, expenseDate: LocalDate, description: String) = AppResult.Success(Unit)
            override suspend fun voidPayment(organizationId: String, paymentId: String, voidReason: String) = AppResult.Success(Unit)
        }
        val propertyRepo = object : PropertyRepository {
            override suspend fun getProperties(organizationId: String) = AppResult.Success(emptyList<Property>())
            override suspend fun getOwners(organizationId: String) = AppResult.Success(emptyList<Owner>())
            override suspend fun createOwner(organizationId: String, fullName: String, phone: String, nationalId: String) = error("Unused")
            override suspend fun createProperty(organizationId: String, ownerId: String, name: String, type: PropertyType, address: String, city: String) = error("Unused")
            override suspend fun updateProperty(propertyId: String, name: String, type: PropertyType, address: String, city: String) = error("Unused")
            override suspend fun getUnitsByProperty(organizationId: String, propertyId: String) = AppResult.Success(emptyList<UnitItem>())
            override suspend fun createUnit(organizationId: String, propertyId: String, unitNumber: String, unitType: UnitType, floor: Int, bedrooms: Int, bathrooms: Int, areaSqm: Double, rentAmount: BigDecimal) = error("Unused")
            override suspend fun updateUnit(unitId: String, unitNumber: String, unitType: UnitType, floor: Int, bedrooms: Int, bathrooms: Int, areaSqm: Double, rentAmount: BigDecimal) = error("Unused")
            override suspend fun updateUnitOperationalStatus(organizationId: String, unitId: String, status: UnitOperationalStatus) = error("Unused")
            override suspend fun updateOwner(organizationId: String, ownerId: String, fullName: String, phone: String, nationalId: String) = error("Unused")
        }
        val leaseRepo = object : LeaseRepository {
            override suspend fun getLeases(organizationId: String) = AppResult.Success(emptyList<Lease>())
            override suspend fun getTenants(organizationId: String) = AppResult.Success(emptyList<Tenant>())
            override suspend fun createTenant(organizationId: String, fullName: String, phone: String, nationalId: String) = error("Unused")
            override suspend fun createAndActivateLease(organizationId: String, unitId: String, tenantId: String, leaseNumber: String, startDate: LocalDate, endDate: LocalDate, totalAmount: BigDecimal, securityDeposit: BigDecimal, currency: String, frequency: PaymentFrequency) = error("Unused")
            override suspend fun getInstallmentsByLease(organizationId: String, leaseId: String) = AppResult.Success(emptyList<RentInstallment>())
            override suspend fun terminateLease(leaseId: String, organizationId: String): AppResult<LeaseTerminationResult> = error("Unused")
            override suspend fun updateTenant(organizationId: String, tenantId: String, fullName: String, phone: String, nationalId: String) = error("Unused")
        }

        val vm = FinanceViewModel(financeRepo, propertyRepo, leaseRepo)
        vm.loadData("org-a")
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)

        vm.clearState()
        gate.complete(
            AppResult.Success(
                listOf(
                    PaymentTransaction(
                        id = "pay-1",
                        organizationId = "org-a",
                        leaseId = "l-1",
                        installmentId = "i-1",
                        receiptNumber = "REC-1",
                        amount = BigDecimal("500.00"),
                        paymentDate = LocalDate.of(2026, 1, 15),
                        paymentMethod = PaymentMethod.CASH
                    )
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.payments.isEmpty())
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `cached CurrencyFormatter preserves Latin digits and fraction rules across locales`() {
        val locales = listOf(
            Locale.forLanguageTag("en"),
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("fa")
        )
        locales.forEach { locale ->
            val intText = CurrencyFormatter.formatInt(42, locale)
            val pctText = CurrencyFormatter.formatPercent(75.5, locale)
            val numText = CurrencyFormatter.formatNumber(BigDecimal("1234.50"), locale)

            assertEquals("42", intText.filter { it.isDigit() })
            assertEquals("755", pctText.filter { it.isDigit() })
            assertEquals("12345", numText.filter { it.isDigit() })
            assertTrue("Expected Latin digits in '$pctText' for $locale", pctText.all { it !in '\u0660'..'\u0669' && it !in '\u06F0'..'\u06F9' })
            assertTrue("Expected Latin digits in '$numText' for $locale", numText.all { it !in '\u0660'..'\u0669' && it !in '\u06F0'..'\u06F9' })
            val rounded = CurrencyFormatter.formatNumber(BigDecimal("12.349"), locale)
            assertEquals("1235", rounded.filter { it.isDigit() })
            // Repeat call hits thread-local cache and must stay identical
            assertEquals(intText, CurrencyFormatter.formatInt(42, locale))
            assertEquals(pctText, CurrencyFormatter.formatPercent(75.5, locale))
            assertEquals(numText, CurrencyFormatter.formatNumber(BigDecimal("1234.50"), locale))
        }
    }

    @Test
    fun `cached DateFormatter preserves yyyy MM dd format and Latin digits across locales`() {
        val date = LocalDate.of(2026, 12, 20)
        val locales = listOf(
            Locale.forLanguageTag("en"),
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("fa")
        )
        locales.forEach { locale ->
            val formatted = DateFormatter.formatDate(date, locale = locale)
            assertEquals("2026/12/20", formatted)
            // Repeat call hits ConcurrentHashMap cache
            assertEquals("2026/12/20", DateFormatter.formatDate(date, locale = locale))
        }
    }
}
