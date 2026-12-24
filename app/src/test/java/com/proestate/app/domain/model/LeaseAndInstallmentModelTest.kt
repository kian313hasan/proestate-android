package com.proestate.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class LeaseAndInstallmentModelTest {

    private val today: LocalDate = LocalDate.now()

    private fun lease(status: LeaseStatus, effectiveEndDate: LocalDate) = Lease(
        id = "lease-1",
        organizationId = "org-1",
        unitId = "unit-1",
        unitNumber = "101",
        propertyName = "Tower A",
        tenantId = "tenant-1",
        tenantName = "Tenant",
        leaseNumber = "L-100",
        startDate = today.minusMonths(6),
        endDate = effectiveEndDate,
        effectiveEndDate = effectiveEndDate,
        totalContractAmount = BigDecimal("12000.00"),
        securityDeposit = BigDecimal("1000.00"),
        currencyCode = "USD",
        paymentFrequency = PaymentFrequency.MONTHLY,
        status = status
    )

    private fun installment(
        status: InstallmentStatus,
        dueDate: LocalDate,
        amountDue: BigDecimal = BigDecimal("1000.00"),
        amountPaid: BigDecimal = BigDecimal.ZERO
    ) = RentInstallment(
        id = "inst-1",
        organizationId = "org-1",
        leaseId = "lease-1",
        leaseNumber = "L-100",
        installmentNumber = 1,
        dueDate = dueDate,
        amountDue = amountDue,
        amountPaid = amountPaid,
        currencyCode = "USD",
        status = status
    )

    @Test
    fun `lease uiStatus treats only past-due ACTIVE leases as EXPIRED`() {
        assertEquals(LeaseStatus.EXPIRED, lease(LeaseStatus.ACTIVE, today.minusDays(1)).uiStatus)
        assertEquals(LeaseStatus.ACTIVE, lease(LeaseStatus.ACTIVE, today).uiStatus)
        assertEquals(LeaseStatus.ACTIVE, lease(LeaseStatus.ACTIVE, today.plusDays(1)).uiStatus)

        for (nonActive in listOf(LeaseStatus.DRAFT, LeaseStatus.TERMINATED, LeaseStatus.EXPIRED)) {
            for (date in listOf(today.minusDays(1), today, today.plusDays(1))) {
                assertEquals(
                    "Expected $nonActive unchanged on $date",
                    nonActive,
                    lease(nonActive, date).uiStatus
                )
            }
        }
    }

    @Test
    fun `installment uiStatus edge dates for every status`() {
        // UNPAID transitions to OVERDUE strictly before today
        assertEquals(InstallmentStatus.OVERDUE, installment(InstallmentStatus.UNPAID, today.minusDays(1)).uiStatus)
        assertEquals(InstallmentStatus.UNPAID, installment(InstallmentStatus.UNPAID, today).uiStatus)
        assertEquals(InstallmentStatus.UNPAID, installment(InstallmentStatus.UNPAID, today.plusDays(1)).uiStatus)

        // PARTIALLY_PAID transitions to OVERDUE strictly before today
        assertEquals(InstallmentStatus.OVERDUE, installment(InstallmentStatus.PARTIALLY_PAID, today.minusDays(1)).uiStatus)
        assertEquals(InstallmentStatus.PARTIALLY_PAID, installment(InstallmentStatus.PARTIALLY_PAID, today).uiStatus)
        assertEquals(InstallmentStatus.PARTIALLY_PAID, installment(InstallmentStatus.PARTIALLY_PAID, today.plusDays(1)).uiStatus)

        // PAID and CANCELLED are terminal and never become OVERDUE
        assertEquals(InstallmentStatus.PAID, installment(InstallmentStatus.PAID, today.minusDays(1)).uiStatus)
        assertEquals(InstallmentStatus.CANCELLED, installment(InstallmentStatus.CANCELLED, today.minusDays(1)).uiStatus)

        // Explicit OVERDUE remains OVERDUE even if dueDate is tomorrow
        assertEquals(InstallmentStatus.OVERDUE, installment(InstallmentStatus.OVERDUE, today.plusDays(1)).uiStatus)
    }

    @Test
    fun `installment remainingBalance and isFullyPaid handle partial scale and overpayment`() {
        val partial = installment(
            status = InstallmentStatus.PARTIALLY_PAID,
            dueDate = today,
            amountDue = BigDecimal("1000.50"),
            amountPaid = BigDecimal("400.25")
        )
        assertEquals(0, BigDecimal("600.25").compareTo(partial.remainingBalance))
        assertFalse(partial.isFullyPaid)

        val paidDifferentScale = installment(
            status = InstallmentStatus.PAID,
            dueDate = today,
            amountDue = BigDecimal("1000.00"),
            amountPaid = BigDecimal("1000")
        )
        assertEquals(0, BigDecimal.ZERO.compareTo(paidDifferentScale.remainingBalance))
        assertTrue(paidDifferentScale.isFullyPaid)

        val overpaid = installment(
            status = InstallmentStatus.PAID,
            dueDate = today,
            amountDue = BigDecimal("1000.00"),
            amountPaid = BigDecimal("1200.00")
        )
        assertEquals(0, BigDecimal.ZERO.compareTo(overpaid.remainingBalance))
        assertTrue(overpaid.isFullyPaid)
    }
}
