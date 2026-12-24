package com.proestate.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TenantDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("national_id") val nationalId: String = "",
    @SerialName("phone") val phone: String = "",
    @SerialName("email") val email: String = "",
    @SerialName("emergency_contact") val emergencyContact: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class LeaseDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("unit_id") val unitId: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("lease_number") val leaseNumber: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    @SerialName("effective_end_date") val effectiveEndDate: String,
    @SerialName("total_contract_amount") val totalContractAmount: Double,
    @SerialName("security_deposit") val securityDeposit: Double = 0.0,
    @SerialName("currency_code") val currencyCode: String = "USD",
    @SerialName("payment_frequency") val paymentFrequency: String = "MONTHLY",
    @SerialName("status") val status: String = "ACTIVE",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class RentInstallmentDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("lease_id") val leaseId: String,
    @SerialName("installment_number") val installmentNumber: Int,
    @SerialName("due_date") val dueDate: String,
    @SerialName("amount_due") val amountDue: Double,
    @SerialName("amount_paid") val amountPaid: Double = 0.0,
    @SerialName("currency_code") val currencyCode: String = "USD",
    @SerialName("status") val status: String = "UNPAID"
)

@Serializable
data class TerminateLeaseResultDto(
    @SerialName("success") val success: Boolean,
    @SerialName("lease_id") val leaseId: String,
    @SerialName("effective_end_date") val effectiveEndDate: String,
    @SerialName("cancelled_installments") val cancelledInstallments: Int,
    @SerialName("message") val message: String? = null
)