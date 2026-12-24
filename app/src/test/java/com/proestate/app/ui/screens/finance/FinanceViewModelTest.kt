package com.proestate.app.ui.screens.finance

import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem

import com.proestate.app.test.FakeFinanceRepository
import com.proestate.app.test.FakePropertyRepository
import com.proestate.app.test.FakeLeaseRepository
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
class FinanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var financeRepo: FakeFinanceRepository
    private lateinit var propertyRepo: FakePropertyRepository
    private lateinit var leaseRepo: FakeLeaseRepository
    private lateinit var viewModel: FinanceViewModel

    @Before
    fun setup() {
        financeRepo = FakeFinanceRepository()
        propertyRepo = FakePropertyRepository()
        leaseRepo = FakeLeaseRepository()
        viewModel = FinanceViewModel(financeRepo, propertyRepo, leaseRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isRecording)
        assertTrue(state.payments.isEmpty())
        assertTrue(state.expenses.isEmpty())
        assertTrue(state.pendingInstallments.isEmpty())
        assertTrue(state.properties.isEmpty())
        assertTrue(state.leases.isEmpty())
        assertTrue(state.units.isEmpty())
        assertNull(state.errorMessage)
        assertNull(state.successMessage)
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

        val payment = PaymentTransaction(
            id = "pay-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            installmentId = "inst-1",
            receiptNumber = "REC-001",
            amount = BigDecimal("1000"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = ""
        )
        financeRepo.addPayment(payment)

        val expense = Expense(
            id = "exp-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Test Property",
            unitId = null,
            unitNumber = "",
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal("500"),
            expenseDate = LocalDate.now(),
            description = "Repair"
        )
        financeRepo.addExpense(expense)

        val installment = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(installment)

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
            operationalStatus = com.proestate.app.domain.model.UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = com.proestate.app.domain.model.UnitOccupancyStatus.VACANT
        )
        financeRepo.addUnit(unit)

        viewModel.loadData("org-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.payments.size)
        assertEquals(1, state.expenses.size)
        assertEquals(1, state.pendingInstallments.size)
        assertEquals(1, state.properties.size)
        assertEquals(1, state.units.size)
        assertNull(state.errorMessage)
    }

    @Test
    fun `recordPayment with zero amount shows error`() = runTest {
        val installment = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(installment)

        viewModel.recordPayment(
            orgId = "org-1",
            installment = installment,
            receiptNumber = "REC-001",
            amount = BigDecimal.ZERO,
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "",
            onSuccess = {}
        )

        assertEquals(UiText.Res(R.string.err_invalid_amount), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `recordPayment with invalid amount shows error`() = runTest {
        val installment = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(installment)

        var callbackInvoked = false
        viewModel.recordPayment(
            orgId = "org-1",
            installment = installment,
            receiptNumber = "REC-001",
            amount = BigDecimal("-100"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "",
            onSuccess = { callbackInvoked = true }
        )

        assertEquals(UiText.Res(R.string.err_invalid_amount), viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertFalse(callbackInvoked)
    }

    @Test
    fun `recordPayment success updates state`() = runTest {
        val installment = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(installment)

        var callbackInvoked = false
        viewModel.recordPayment(
            orgId = "org-1",
            installment = installment,
            receiptNumber = "REC-001",
            amount = BigDecimal("1000"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "Test payment",
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_payment_recorded), viewModel.uiState.value.successMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `recordPayment overpayment shows error`() = runTest {
        val installment = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(installment)

        viewModel.recordPayment(
            orgId = "org-1",
            installment = installment,
            receiptNumber = "REC-001",
            amount = BigDecimal("2000"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "",
            onSuccess = {}
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.err_overpayment), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `recordExpense with blank property shows error`() = runTest {
        viewModel.recordExpense(
            orgId = "org-1",
            propertyId = "",
            unitId = null,
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal("500"),
            expenseDate = LocalDate.now(),
            description = "Test",
            onSuccess = {}
        )

        assertEquals(UiText.Res(R.string.no_properties_for_expense), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `recordExpense success updates state`() = runTest {
        var callbackInvoked = false
        viewModel.recordExpense(
            orgId = "org-1",
            propertyId = "prop-1",
            unitId = null,
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal("500"),
            expenseDate = LocalDate.now(),
            description = "Test expense",
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_expense_recorded), viewModel.uiState.value.successMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `voidPayment success updates state`() = runTest {
        val payment = PaymentTransaction(
            id = "pay-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            installmentId = "inst-1",
            receiptNumber = "REC-001",
            amount = BigDecimal("1000"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = ""
        )
        financeRepo.addPayment(payment)

        var callbackInvoked = false
        viewModel.voidPayment(
            orgId = "org-1",
            paymentId = "pay-1",
            voidReason = "Test void",
            onSuccess = { callbackInvoked = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.msg_payment_voided), viewModel.uiState.value.successMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertTrue(callbackInvoked)
    }

    @Test
    fun `loadAllInstallments with filters`() = runTest {
        val inst1 = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "LEASE-001",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        val inst2 = RentInstallment(
            id = "inst-2",
            organizationId = "org-1",
            leaseId = "lease-2",
            leaseNumber = "LEASE-002",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal("1000"),
            currencyCode = "USD",
            status = InstallmentStatus.PAID
        )
        financeRepo.addInstallment(inst1)
        financeRepo.addInstallment(inst2)

        viewModel.loadAllInstallments(
            orgId = "org-1",
            statusFilter = InstallmentStatus.UNPAID
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.allInstallments.size)
        assertEquals(InstallmentStatus.UNPAID, viewModel.uiState.value.allInstallments[0].status)
        assertEquals(InstallmentStatus.UNPAID, viewModel.uiState.value.installmentsStatusFilter)
    }

    @Test
    fun `clearInstallmentsFilters resets filters`() = runTest {
        viewModel.loadAllInstallments(
            orgId = "org-1",
            statusFilter = InstallmentStatus.UNPAID,
            propertyIdFilter = "prop-1",
            leaseIdFilter = "lease-1"
        )
        advanceUntilIdle()

        viewModel.clearInstallmentsFilters()

        assertNull(viewModel.uiState.value.installmentsStatusFilter)
        assertNull(viewModel.uiState.value.installmentsPropertyFilter)
        assertNull(viewModel.uiState.value.installmentsLeaseFilter)
    }

    @Test
    fun `clearMessages clears error and success`() = runTest {
        financeRepo.setShouldFail(true, "Error")
        viewModel.loadData("org-1")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearMessages()

        assertNull(viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.successMessage)
    }

    @Test
    fun `loadAllInstallments filters overdue by computed uiStatus and lease`() = runTest {
        val today = LocalDate.now()
        val items = listOf(
            RentInstallment("inst-past-unpaid", "org-1", "lease-1", "L-1", 1, today.minusDays(5), BigDecimal("1000"), BigDecimal.ZERO, "USD", InstallmentStatus.UNPAID),
            RentInstallment("inst-past-partial", "org-1", "lease-2", "L-2", 1, today.minusDays(2), BigDecimal("1000"), BigDecimal("300"), "USD", InstallmentStatus.PARTIALLY_PAID),
            RentInstallment("inst-past-paid", "org-1", "lease-1", "L-1", 2, today.minusDays(10), BigDecimal("1000"), BigDecimal("1000"), "USD", InstallmentStatus.PAID),
            RentInstallment("inst-past-cancelled", "org-1", "lease-1", "L-1", 3, today.minusDays(10), BigDecimal("1000"), BigDecimal.ZERO, "USD", InstallmentStatus.CANCELLED),
            RentInstallment("inst-today-unpaid", "org-1", "lease-1", "L-1", 4, today, BigDecimal("1000"), BigDecimal.ZERO, "USD", InstallmentStatus.UNPAID),
            RentInstallment("inst-future-unpaid", "org-1", "lease-2", "L-2", 2, today.plusDays(15), BigDecimal("1000"), BigDecimal.ZERO, "USD", InstallmentStatus.UNPAID)
        )
        items.forEach(financeRepo::addInstallment)

        viewModel.loadAllInstallments("org-1", statusFilter = InstallmentStatus.OVERDUE)
        advanceUntilIdle()
        assertEquals(
            setOf("inst-past-unpaid", "inst-past-partial"),
            viewModel.uiState.value.allInstallments.map { it.id }.toSet()
        )

        viewModel.loadAllInstallments("org-1", statusFilter = InstallmentStatus.UNPAID)
        advanceUntilIdle()
        assertEquals(
            setOf("inst-today-unpaid", "inst-future-unpaid"),
            viewModel.uiState.value.allInstallments.map { it.id }.toSet()
        )

        viewModel.loadAllInstallments(
            orgId = "org-1",
            statusFilter = InstallmentStatus.OVERDUE,
            leaseIdFilter = "lease-2"
        )
        advanceUntilIdle()
        assertEquals(
            listOf("inst-past-partial"),
            viewModel.uiState.value.allInstallments.map { it.id }
        )
    }

    @Test
    fun `partial payment settlement and overpayment guard update state and callbacks correctly`() = runTest {
        val inst = RentInstallment(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            leaseNumber = "L-1",
            installmentNumber = 1,
            dueDate = LocalDate.now(),
            amountDue = BigDecimal("1000"),
            amountPaid = BigDecimal.ZERO,
            currencyCode = "USD",
            status = InstallmentStatus.UNPAID
        )
        financeRepo.addInstallment(inst)

        var successCount = 0
        var dashboardRefreshCount = 0
        viewModel.recordPayment(
            orgId = "org-1",
            installment = inst,
            receiptNumber = "REC-1A",
            amount = BigDecimal("400"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            notes = "",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        advanceUntilIdle()

        val afterPartial = viewModel.uiState.value.pendingInstallments.single { it.id == "inst-1" }
        assertEquals(InstallmentStatus.PARTIALLY_PAID, afterPartial.status)
        assertEquals(0, BigDecimal("600").compareTo(afterPartial.remainingBalance))
        assertEquals(1, successCount)
        assertEquals(1, dashboardRefreshCount)

        // Overpayment against remaining 600 must fail without calling callbacks
        viewModel.recordPayment(
            orgId = "org-1",
            installment = afterPartial,
            receiptNumber = "REC-1-BAD",
            amount = BigDecimal("700"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.err_overpayment), viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(1, successCount)
        assertEquals(1, dashboardRefreshCount)

        // Exact remaining balance settles installment to PAID
        viewModel.recordPayment(
            orgId = "org-1",
            installment = afterPartial,
            receiptNumber = "REC-1B",
            amount = BigDecimal("600"),
            paymentDate = LocalDate.now(),
            paymentMethod = PaymentMethod.CASH,
            notes = "",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.pendingInstallments.none { it.id == "inst-1" })
        assertEquals(2, successCount)
        assertEquals(2, dashboardRefreshCount)
    }

    @Test
    fun `recordExpense rejects zero negative and null property without callbacks`() = runTest {
        var successCount = 0
        var dashboardRefreshCount = 0

        viewModel.recordExpense(
            orgId = "org-1",
            propertyId = "prop-1",
            unitId = null,
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal.ZERO,
            expenseDate = LocalDate.now(),
            description = "Zero",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        assertEquals(UiText.Res(R.string.err_invalid_amount), viewModel.uiState.value.errorMessage)

        viewModel.recordExpense(
            orgId = "org-1",
            propertyId = "prop-1",
            unitId = null,
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal("-25"),
            expenseDate = LocalDate.now(),
            description = "Negative",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        assertEquals(UiText.Res(R.string.err_invalid_amount), viewModel.uiState.value.errorMessage)

        viewModel.recordExpense(
            orgId = "org-1",
            propertyId = null,
            unitId = null,
            category = ExpenseCategory.MAINTENANCE,
            amount = BigDecimal("100"),
            expenseDate = LocalDate.now(),
            description = "No property",
            onSuccess = { successCount++ },
            onDashboardRefresh = { dashboardRefreshCount++ }
        )
        assertEquals(UiText.Res(R.string.no_properties_for_expense), viewModel.uiState.value.errorMessage)
        assertEquals(0, successCount)
        assertEquals(0, dashboardRefreshCount)
    }

    @Test
    fun `voidPayment on already voided payment maps err_already_voided and skips onSuccess`() = runTest {
        financeRepo.addPayment(
            PaymentTransaction(
                id = "pay-voided",
                organizationId = "org-1",
                leaseId = "lease-1",
                installmentId = "inst-1",
                receiptNumber = "REC-V",
                amount = BigDecimal("500"),
                paymentDate = LocalDate.now(),
                paymentMethod = PaymentMethod.CASH,
                status = "VOIDED",
                voidReason = "Already reversed"
            )
        )

        var successCalled = false
        viewModel.voidPayment(
            orgId = "org-1",
            paymentId = "pay-voided",
            voidReason = "Second attempt",
            onSuccess = { successCalled = true }
        )
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.err_already_voided), viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isRecording)
        assertFalse(successCalled)
    }
}
