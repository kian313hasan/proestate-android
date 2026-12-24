package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseTerminationResult
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import java.math.BigDecimal
import java.time.LocalDate

interface LeaseRepository {
    suspend fun getLeases(organizationId: String): AppResult<List<Lease>>
    suspend fun getTenants(organizationId: String): AppResult<List<Tenant>>
    suspend fun createTenant(
        organizationId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant>
    suspend fun updateTenant(
        organizationId: String,
        tenantId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant>
    suspend fun createAndActivateLease(
        organizationId: String,
        unitId: String,
        tenantId: String,
        leaseNumber: String,
        startDate: LocalDate,
        endDate: LocalDate,
        totalAmount: BigDecimal,
        securityDeposit: BigDecimal,
        currency: String,
        frequency: PaymentFrequency
    ): AppResult<Unit>
    suspend fun getInstallmentsByLease(organizationId: String, leaseId: String): AppResult<List<RentInstallment>>
    suspend fun terminateLease(leaseId: String, organizationId: String): AppResult<LeaseTerminationResult>
}