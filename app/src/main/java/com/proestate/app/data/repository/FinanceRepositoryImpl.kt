package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.data.remote.dto.CreateUnitDto
import com.proestate.app.data.remote.dto.ExpenseDto
import com.proestate.app.data.remote.dto.LeaseDto
import com.proestate.app.data.remote.dto.PaymentAllocationDto
import com.proestate.app.data.remote.dto.PaymentDto
import com.proestate.app.data.remote.dto.PropertyDto
import com.proestate.app.data.remote.dto.RentInstallmentDto
import com.proestate.app.data.remote.dto.TenantDto
import com.proestate.app.data.remote.dto.UnitWithOccupancyDto
import com.proestate.app.data.remote.mapper.toDomain
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.repository.FinanceRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class FinanceRepositoryImpl(
    private val supabaseClient: SupabaseClient
) : FinanceRepository {

    override suspend fun getPayments(organizationId: String): AppResult<List<PaymentTransaction>> {
        return try {
            coroutineScope {
            val paymentsDeferred = async {
                supabaseClient.postgrest.from("payments")
                    .select {
                        filter { eq("organization_id", organizationId) }
                        order("payment_date", Order.DESCENDING)
                    }
                    .decodeList<PaymentDto>()
            }
            val allocationsDeferred = async {
                supabaseClient.postgrest.from("payment_allocations")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<PaymentAllocationDto>()
            }
            val installmentsDeferred = async {
                supabaseClient.postgrest.from("rent_installments")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<RentInstallmentDto>()
            }
            val leasesDeferred = async {
                supabaseClient.postgrest.from("leases")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<LeaseDto>()
            }
            val unitsDeferred = async {
                supabaseClient.postgrest.from("units")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<CreateUnitDto>()
            }
            val propertiesDeferred = async {
                supabaseClient.postgrest.from("properties")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<PropertyDto>()
            }
            val tenantsDeferred = async {
                supabaseClient.postgrest.from("tenants")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<TenantDto>()
            }

            val payments = paymentsDeferred.await()
            val allocations = allocationsDeferred.await()
            val installments = installmentsDeferred.await()
            val leasesMap = leasesDeferred.await().associateBy { it.id }
            val unitsMap = unitsDeferred.await().associateBy { it.id }
            val propertiesMap = propertiesDeferred.await().associateBy { it.id }
            val tenantsMap = tenantsDeferred.await().associateBy { it.id }
            val installmentsMap = installments.associateBy { it.id }

            val allocationsByPayment = allocations.groupBy { it.paymentId }

            val domainList = payments.map { p ->
                val allocList = allocationsByPayment[p.id] ?: emptyList()
                val firstInstallment = allocList.firstOrNull()?.let { installmentsMap[it.installmentId] }
                val lease = firstInstallment?.leaseId?.let { leasesMap[it] } ?: leasesMap[p.leaseId]
                val unit = lease?.let { unitsMap[it.unitId] }
                val property = unit?.let { propertiesMap[it.propertyId] }
                val tenant = tenantsMap[p.tenantId] ?: lease?.tenantId?.let { tenantsMap[it] }
                val installmentNumbers = allocList.mapNotNull { a -> installmentsMap[a.installmentId]?.installmentNumber }
                    .distinct()
                    .sorted()
                p.toDomain(leaseNumber = lease?.leaseNumber ?: "").copy(
                    propertyName = property?.name ?: "",
                    unitNumber = unit?.unitNumber ?: "",
                    tenantName = tenant?.fullName ?: "",
                    installmentId = if (installmentNumbers.size == 1) installmentsMap[allocList.first().installmentId]?.id ?: "" else "",
                    installmentNumber = installmentNumbers.singleOrNull(),
                    installmentNumbers = installmentNumbers,
                    voidReason = p.voidReason,
                    notes = if (installmentNumbers.size > 1) "Installments: ${installmentNumbers.joinToString(", ") { "#$it" }}" else ""
                )
            }
            AppResult.Success(domainList)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_payments_failed", e)
        }
    }

    override suspend fun getExpenses(organizationId: String): AppResult<List<Expense>> {
        return try {
            coroutineScope {
            val expensesDeferred = async {
                supabaseClient.postgrest.from("expenses")
                    .select {
                        filter { eq("organization_id", organizationId) }
                        order("expense_date", Order.DESCENDING)
                    }
                    .decodeList<ExpenseDto>()
            }
            val propertiesDeferred = async {
                supabaseClient.postgrest.from("properties")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<PropertyDto>()
            }
            val unitsDeferred = async {
                supabaseClient.postgrest.from("units")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<CreateUnitDto>()
            }

            val expenses = expensesDeferred.await()
            val propertiesMap = propertiesDeferred.await().associateBy { it.id }
            val unitsMap = unitsDeferred.await().associateBy { it.id }

            val domainList = expenses.map { exp ->
                val prop = propertiesMap[exp.propertyId]
                val unit = exp.unitId?.let { unitsMap[it] }
                exp.toDomain(
                    propertyName = prop?.name ?: "",
                    unitNumber = unit?.unitNumber ?: ""
                )
            }
            AppResult.Success(domainList)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_expenses_failed", e)
        }
    }

    override suspend fun getPendingInstallments(organizationId: String): AppResult<List<RentInstallment>> {
        return try {
            coroutineScope {
            val installmentsDeferred = async {
                supabaseClient.postgrest.from("rent_installments")
                    .select {
                        filter {
                            eq("organization_id", organizationId)
                            neq("status", "PAID")
                            neq("status", "CANCELLED")
                        }
                    }
                    .decodeList<RentInstallmentDto>()
            }
            val leasesDeferred = async {
                supabaseClient.postgrest.from("leases")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<LeaseDto>()
            }

            val installments = installmentsDeferred.await()
            val leasesMap = leasesDeferred.await().associateBy { it.id }

            val domainList = installments.map { inst ->
                val lease = leasesMap[inst.leaseId]
                inst.toDomain(leaseNumber = lease?.leaseNumber ?: "")
            }.sortedBy { it.dueDate }

            AppResult.Success(domainList)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_pending_installments_failed", e)
        }
    }

    override suspend fun getAllInstallments(
        organizationId: String,
        statusFilter: InstallmentStatus?,
        propertyIdFilter: String?,
        leaseIdFilter: String?
    ): AppResult<List<RentInstallment>> {
        return try {
            coroutineScope {
            val installmentsDeferred = async {
                supabaseClient.postgrest.from("rent_installments")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<RentInstallmentDto>()
            }
            val leasesDeferred = async {
                supabaseClient.postgrest.from("leases")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<LeaseDto>()
            }
            val unitsDeferred = async {
                supabaseClient.postgrest.from("units")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<CreateUnitDto>()
            }
            val propertiesDeferred = async {
                supabaseClient.postgrest.from("properties")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<PropertyDto>()
            }
            val tenantsDeferred = async {
                supabaseClient.postgrest.from("tenants")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<TenantDto>()
            }

            var installments = installmentsDeferred.await()
            val leasesMap = leasesDeferred.await().associateBy { it.id }
            val unitsMap = unitsDeferred.await().associateBy { it.id }
            val propertiesMap = propertiesDeferred.await().associateBy { it.id }
            val tenantsMap = tenantsDeferred.await().associateBy { it.id }

            if (propertyIdFilter != null || leaseIdFilter != null) {
                installments = installments.filter { inst ->
                    val lease = leasesMap[inst.leaseId]
                    if (leaseIdFilter != null && lease?.id != leaseIdFilter) return@filter false
                    if (propertyIdFilter != null) {
                        val unit = lease?.let { unitsMap[it.unitId] }
                        if (unit?.propertyId != propertyIdFilter) return@filter false
                    }
                    true
                }
            }

            var domainList = installments.map { inst ->
                val lease = leasesMap[inst.leaseId]
                val unit = lease?.let { unitsMap[it.unitId] }
                val property = unit?.let { propertiesMap[it.propertyId] }
                val tenant = lease?.tenantId?.let { tenantsMap[it] }
                inst.toDomain(leaseNumber = lease?.leaseNumber ?: "").copy(
                    propertyName = property?.name ?: "",
                    unitNumber = unit?.unitNumber ?: "",
                    tenantName = tenant?.fullName ?: ""
                )
            }

            if (statusFilter != null) {
                domainList = domainList.filter { it.uiStatus == statusFilter }
            }

            AppResult.Success(domainList.sortedBy { it.dueDate })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_installments_failed", e)
        }
    }

    override suspend fun getUnits(organizationId: String): AppResult<List<UnitItem>> {
        return try {
            val list = try {
                supabaseClient.postgrest.from("units_with_occupancy")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<UnitWithOccupancyDto>()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                supabaseClient.postgrest.from("units")
                    .select { filter { eq("organization_id", organizationId) } }
                    .decodeList<UnitWithOccupancyDto>()
            }
            AppResult.Success(list.map { it.toDomain() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_units_failed", e)
        }
    }

    override suspend fun recordRentPayment(
        organizationId: String,
        leaseId: String,
        installmentId: String,
        receiptNumber: String,
        amount: BigDecimal,
        paymentDate: LocalDate,
        paymentMethod: PaymentMethod,
        notes: String
    ): AppResult<Unit> {
        return try {
            val params = buildJsonObject {
                put("p_org_id", organizationId)
                put("p_installment_id", installmentId)
                put("p_amount", amount.toDouble())
                put("p_payment_method", paymentMethod.name)
                put("p_reference_number", receiptNumber)
                put("p_idempotency_key", UUID.randomUUID().toString())
                put("p_payment_date", paymentDate.toString())
            }
            supabaseClient.postgrest.rpc("record_installment_payment", params)
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_record_payment_failed", e)
        }
    }

    override suspend fun recordExpense(
        organizationId: String,
        propertyId: String?,
        unitId: String?,
        category: ExpenseCategory,
        amount: BigDecimal,
        expenseDate: LocalDate,
        description: String
    ): AppResult<Unit> {
        if (propertyId.isNullOrBlank()) {
            return AppResult.Error("PROPERTY_REQUIRED")
        }
        val currentUserId = supabaseClient.auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() }
            ?: return AppResult.Error("err_no_auth_user")
        return try {
            val expenseJson = buildJsonObject {
                put("id", UUID.randomUUID().toString())
                put("organization_id", organizationId)
                put("property_id", propertyId)
                if (!unitId.isNullOrBlank()) {
                    put("unit_id", unitId)
                }
                put("category", category.name)
                put("amount", amount.toDouble())
                put("expense_date", expenseDate.toString())
                put("description", description)
                put("recorded_by", currentUserId)
            }
            supabaseClient.postgrest.from("expenses").insert(expenseJson)
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_record_expense_failed", e)
        }
    }

    override suspend fun voidPayment(
        organizationId: String,
        paymentId: String,
        voidReason: String
    ): AppResult<Unit> {
        return try {
            val params = buildJsonObject {
                put("p_org_id", organizationId)
                put("p_payment_id", paymentId)
                put("p_void_reason", voidReason)
            }
            supabaseClient.postgrest.rpc("void_payment", params)
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_void_payment_failed", e)
        }
    }
}
