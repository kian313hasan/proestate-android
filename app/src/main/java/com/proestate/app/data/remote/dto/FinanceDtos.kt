package com.proestate.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * مطابق لجدول payments في قاعدة البيانات (migration 002):
 * (id, organization_id, lease_id, tenant_id, amount, currency_code, payment_date,
 *  payment_method, reference_number, idempotency_key, status, void_reason, recorded_by, created_at)
 */
@Serializable
data class PaymentDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("lease_id") val leaseId: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("amount") val amount: Double,
    @SerialName("currency_code") val currencyCode: String = "USD",
    @SerialName("payment_date") val paymentDate: String,
    @SerialName("payment_method") val paymentMethod: String = "CASH",
    @SerialName("reference_number") val referenceNumber: String = "",
    @SerialName("idempotency_key") val idempotencyKey: String,
    @SerialName("status") val status: String = "POSTED",
    @SerialName("void_reason") val voidReason: String? = null,
    @SerialName("recorded_by") val recordedBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class PaymentAllocationDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("payment_id") val paymentId: String,
    @SerialName("installment_id") val installmentId: String,
    @SerialName("allocated_amount") val allocatedAmount: Double,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ExpenseDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("unit_id") val unitId: String? = null,
    @SerialName("maintenance_request_id") val maintenanceRequestId: String? = null,
    @SerialName("category") val category: String,
    @SerialName("amount") val amount: Double,
    @SerialName("currency_code") val currencyCode: String = "USD",
    @SerialName("expense_date") val expenseDate: String,
    @SerialName("description") val description: String = "",
    @SerialName("recorded_by") val recordedBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
