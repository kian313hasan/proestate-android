package com.proestate.app.domain.model

import java.math.BigDecimal
import java.time.LocalDate

data class Tenant(
    val id: String,
    val organizationId: String,
    val fullName: String,
    val nationalId: String,
    val phone: String,
    val email: String,
    val emergencyContact: String
)

data class Lease(
    val id: String,
    val organizationId: String,
    val unitId: String,
    val unitNumber: String,
    val propertyName: String,
    val tenantId: String,
    val tenantName: String,
    val leaseNumber: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val effectiveEndDate: LocalDate,
    val totalContractAmount: BigDecimal,
    val securityDeposit: BigDecimal,
    val currencyCode: String,
    val paymentFrequency: PaymentFrequency,
    val status: LeaseStatus
) {
    val uiStatus: LeaseStatus
        get() = if (status == LeaseStatus.ACTIVE && effectiveEndDate.isBefore(LocalDate.now())) {
            LeaseStatus.EXPIRED
        } else {
            status
        }
}

data class RentInstallment(
    val id: String,
    val organizationId: String,
    val leaseId: String,
    val leaseNumber: String,
    val installmentNumber: Int,
    val dueDate: LocalDate,
    val amountDue: BigDecimal,
    val amountPaid: BigDecimal,
    val currencyCode: String,
    val status: InstallmentStatus,
    // معلومات مرتبطة عبر leases → units → properties / tenants
    val propertyName: String = "",
    val unitNumber: String = "",
    val tenantName: String = ""
) {
    val remainingBalance: BigDecimal
        get() = amountDue.subtract(amountPaid).max(BigDecimal.ZERO)

    val isFullyPaid: Boolean
        get() = remainingBalance.compareTo(BigDecimal.ZERO) == 0

    /**
     * حالة القسط المحسوبة للـ UI:
     * - إذا كانت الحالة PAID أو CANCELLED → تُستخدم كما هي
     * - إذا كانت UNPAID أو PARTIALLY_PAID وتاريخ الاستحقاق < اليوم → OVERDUE
     * - وإلا → الحالة الأصلية
     */
    val uiStatus: InstallmentStatus
        get() = when (status) {
            InstallmentStatus.PAID, InstallmentStatus.CANCELLED -> status
            InstallmentStatus.UNPAID, InstallmentStatus.PARTIALLY_PAID ->
                if (dueDate.isBefore(LocalDate.now())) InstallmentStatus.OVERDUE else status
            else -> status
        }
}

/**
 * نتيجة إنهاء العقد الفعلية:
 * - cancelledInstallments: الأقساط المستقبلية غير المدفوعة التي أُلغيت فعلاً.
 * - remainingInstallments: أقساط كان يجب إلغاؤها لكن لم تُلغَ (عادةً بسبب صلاحيات RLS).
 */
data class LeaseTerminationResult(
    val cancelledInstallments: Int,
    val remainingInstallments: Int
)