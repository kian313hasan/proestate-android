package com.proestate.app.domain

import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.data.remote.dto.CreateOrganizationResultDto
import com.proestate.app.data.remote.dto.DashboardSummaryDto
import com.proestate.app.data.remote.dto.TerminateLeaseResultDto
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.validation.FinancialValidator
import com.proestate.app.domain.validation.NumericParseResult
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

/**
 * Focused regression suite covering high-risk contract boundaries:
 * - Monetary parsing & NUMERIC(12,2) limits + Latin-digit formatting
 * - Lease & installment lifecycle status transitions
 * - Role permission gates (explicitly pinning audit_logs to ORG_ADMIN + READ_ONLY)
 * - RPC DTO deserialization & SQL/backend error mapping
 */
class HighRiskContractRegressionTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun moneyParsing_enforcesNumeric12_2BoundsAndRejectsScientificNotation() {
        val exactMax = FinancialValidator.parseMonetaryInput("9999999999.99")
        assertTrue(exactMax is NumericParseResult.Valid)
        assertEquals(BigDecimal("9999999999.99"), (exactMax as NumericParseResult.Valid).value)

        val overflow = FinancialValidator.parseMonetaryInput("10000000000.00")
        assertEquals(NumericParseResult.Invalid(R.string.val_amount_out_of_range), overflow)

        val threeDecimals = FinancialValidator.parseMonetaryInput("12.345")
        assertEquals(NumericParseResult.Invalid(R.string.val_decimal_places_max), threeDecimals)

        val scientific = FinancialValidator.parseMonetaryInput("1e5")
        assertEquals(NumericParseResult.Invalid(R.string.val_number_format_invalid), scientific)

        assertEquals(
            NumericParseResult.Invalid(R.string.err_invalid_amount),
            FinancialValidator.parseMonetaryInput("0", allowZero = false)
        )
        assertEquals(
            NumericParseResult.Valid(BigDecimal.ZERO),
            FinancialValidator.parseMonetaryInput("0", allowZero = true)
        )
        assertEquals(
            NumericParseResult.Valid(BigDecimal.ZERO),
            FinancialValidator.parseMonetaryInput("   ", allowZero = true, allowBlankAsZero = true)
        )
    }

    @Test
    fun currencyFormatter_usesLatinDigitsAcrossEnglishArabicAndPersian() {
        val amount = BigDecimal("1234.50")
        val locales = listOf(
            Locale.ENGLISH,
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("fa")
        )
        for (locale in locales) {
            val formatted = CurrencyFormatter.format(amount, "SAR", locale)
            assertTrue("Expected currency suffix in '$formatted'", formatted.contains("SAR"))
            assertTrue("Expected Latin digit '1' in '$formatted'", formatted.contains('1'))
            assertTrue("Expected Latin digit '4' in '$formatted'", formatted.contains('4'))
            assertFalse("Unexpected Arabic-Indic digits in '$formatted'", formatted.any { it in '\u0660'..'\u0669' })
            assertFalse("Unexpected Persian digits in '$formatted'", formatted.any { it in '\u06F0'..'\u06F9' })
        }
    }

    @Test
    fun leaseAndInstallment_uiStatusRespectsTerminalStatesAndOverdueDates() {
        val today = LocalDate.now()

        val activePastLease = sampleLease(
            effectiveEndDate = today.minusDays(1),
            status = LeaseStatus.ACTIVE
        )
        assertEquals(LeaseStatus.EXPIRED, activePastLease.uiStatus)

        val terminatedPastLease = sampleLease(
            effectiveEndDate = today.minusDays(10),
            status = LeaseStatus.TERMINATED
        )
        assertEquals(LeaseStatus.TERMINATED, terminatedPastLease.uiStatus)

        val cancelledPastLease = sampleLease(
            effectiveEndDate = today.minusDays(10),
            status = LeaseStatus.CANCELLED
        )
        assertEquals(LeaseStatus.CANCELLED, cancelledPastLease.uiStatus)

        val unpaidPast = sampleInstallment(
            dueDate = today.minusDays(1),
            amountDue = BigDecimal("500.00"),
            amountPaid = BigDecimal.ZERO,
            status = InstallmentStatus.UNPAID
        )
        assertEquals(InstallmentStatus.OVERDUE, unpaidPast.uiStatus)
        assertEquals(BigDecimal("500.00"), unpaidPast.remainingBalance)
        assertFalse(unpaidPast.isFullyPaid)

        val partialPast = unpaidPast.copy(
            amountPaid = BigDecimal("200.00"),
            status = InstallmentStatus.PARTIALLY_PAID
        )
        assertEquals(InstallmentStatus.OVERDUE, partialPast.uiStatus)
        assertEquals(BigDecimal("300.00"), partialPast.remainingBalance)
        assertFalse(partialPast.isFullyPaid)

        val paidPast = unpaidPast.copy(
            amountPaid = BigDecimal("500.00"),
            status = InstallmentStatus.PAID
        )
        assertEquals(InstallmentStatus.PAID, paidPast.uiStatus)
        assertTrue(paidPast.isFullyPaid)

        val cancelledPast = unpaidPast.copy(status = InstallmentStatus.CANCELLED)
        assertEquals(InstallmentStatus.CANCELLED, cancelledPast.uiStatus)
    }

    @Test
    fun rolePermissions_auditLogsRestrictedToAdminAndReadOnlyAndWritersSeparated() {
        assertTrue(RolePermissions.canViewAuditLogs(UserRole.ORG_ADMIN))
        assertTrue(RolePermissions.canViewAuditLogs(UserRole.READ_ONLY))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.ACCOUNTANT))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.PROPERTY_MANAGER))
        assertFalse(RolePermissions.canViewAuditLogs(UserRole.MAINTENANCE_STAFF))
        assertFalse(RolePermissions.canViewAuditLogs(null))

        assertTrue(RolePermissions.canRecordPayment(UserRole.ACCOUNTANT))
        assertFalse(RolePermissions.canRecordPayment(UserRole.PROPERTY_MANAGER))
        assertFalse(RolePermissions.canCreateLease(UserRole.ACCOUNTANT))
        assertTrue(RolePermissions.canCreateLease(UserRole.PROPERTY_MANAGER))
        assertFalse(RolePermissions.canUpdateMaintenanceStatus(UserRole.READ_ONLY))
        assertTrue(RolePermissions.canUpdateMaintenanceStatus(UserRole.MAINTENANCE_STAFF))
    }

    @Test
    fun rpcDtos_deserializeWithUnknownFieldsIgnored() {
        val terminateDto = json.decodeFromString<TerminateLeaseResultDto>(
            """
            {"success":true,"lease_id":"lease-1","effective_end_date":"2026-12-20",
             "cancelled_installments":4,"message":"OK","extra_field":"ignored"}
            """.trimIndent()
        )
        assertTrue(terminateDto.success)
        assertEquals("lease-1", terminateDto.leaseId)
        assertEquals("2026-12-20", terminateDto.effectiveEndDate)
        assertEquals(4, terminateDto.cancelledInstallments)

        val createOrgDto = json.decodeFromString<CreateOrganizationResultDto>(
            """
            {"success":true,"organization_id":"org-1","name":"Acme","default_currency":"SAR",
             "membership_id":"mem-1","role":"ORG_ADMIN","created_at":"2026-12-20T00:00:00Z","future":1}
            """.trimIndent()
        )
        assertEquals("SAR", createOrgDto.defaultCurrency)
        assertEquals("ORG_ADMIN", createOrgDto.role)

        val dashboardDto = json.decodeFromString<DashboardSummaryDto>(
            """
            {"totalProperties":2,"totalUnits":10,"occupiedUnits":7,"vacantUnits":2,
             "maintenanceUnits":1,"occupancyRatePercentage":77.78,
             "totalCollectedRevenue":5000.5,"totalOverdueAmount":250.25,
             "totalExpenses":1200.0,"netOperatingIncome":3800.5,
             "openMaintenanceRequestsCount":3,"currencyCode":"EUR","extra":true}
            """.trimIndent()
        )
        val summary = dashboardDto.toDomain()
        assertEquals(1, summary.maintenanceUnits)
        assertEquals(BigDecimal("3800.5"), summary.netOperatingIncome)
        assertEquals("EUR", summary.currencyCode)
    }

    @Test
    fun backendErrorMapping_handlesOverlapOverpaymentMaintenanceAndUnknownGracefully() {
        assertEquals(UiText.Res(R.string.err_lease_overlap), backendErrorToUiText("23P01"))
        assertEquals(
            UiText.Res(R.string.err_lease_overlap),
            backendErrorToUiText("exclusion constraint violation")
        )
        assertEquals(UiText.Res(R.string.err_lease_overlap), backendErrorToUiText("LEASE_OVERLAP"))
        // LeaseRepositoryImpl translates raw constraint name to LEASE_OVERLAP; UiText alone maps it safely.
        assertEquals(
            UiText.Res(R.string.err_generic),
            backendErrorToUiText("exclude_overlapping_active_leases violation")
        )
        assertEquals(UiText.Res(R.string.err_overpayment), backendErrorToUiText("OVERPAYMENT"))
        assertEquals(UiText.Res(R.string.err_unit_maintenance), backendErrorToUiText("UNIT_UNDER_MAINTENANCE"))
        assertEquals(
            UiText.Res(R.string.maintenance_blocked_occupied),
            backendErrorToUiText("UNIT_HAS_ACTIVE_LEASE")
        )
        // ALREADY_TERMINATED falls back safely to err_generic.
        assertEquals(UiText.Res(R.string.err_generic), backendErrorToUiText("ALREADY_TERMINATED"))
    }

    private fun sampleLease(effectiveEndDate: LocalDate, status: LeaseStatus): Lease = Lease(
        id = "lease-1",
        organizationId = "org-1",
        unitId = "unit-1",
        unitNumber = "101",
        propertyName = "Building A",
        tenantId = "tenant-1",
        tenantName = "Tenant One",
        leaseNumber = "L-001",
        startDate = effectiveEndDate.minusMonths(6),
        endDate = effectiveEndDate.plusMonths(6),
        effectiveEndDate = effectiveEndDate,
        totalContractAmount = BigDecimal("6000.00"),
        securityDeposit = BigDecimal("500.00"),
        currencyCode = "USD",
        paymentFrequency = PaymentFrequency.MONTHLY,
        status = status
    )

    private fun sampleInstallment(
        dueDate: LocalDate,
        amountDue: BigDecimal,
        amountPaid: BigDecimal,
        status: InstallmentStatus
    ): RentInstallment = RentInstallment(
        id = "inst-1",
        organizationId = "org-1",
        leaseId = "lease-1",
        leaseNumber = "L-001",
        installmentNumber = 1,
        dueDate = dueDate,
        amountDue = amountDue,
        amountPaid = amountPaid,
        currencyCode = "USD",
        status = status
    )
}
