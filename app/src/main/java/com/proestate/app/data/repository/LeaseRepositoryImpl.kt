package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.data.remote.dto.CreateUnitDto
import com.proestate.app.data.remote.dto.LeaseDto
import com.proestate.app.data.remote.dto.PropertyDto
import com.proestate.app.data.remote.dto.RentInstallmentDto
import com.proestate.app.data.remote.dto.TenantDto
import com.proestate.app.data.remote.dto.TerminateLeaseResultDto
import com.proestate.app.data.remote.mapper.toDomain
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseTerminationResult
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.repository.LeaseRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class LeaseRepositoryImpl(
    private val supabaseClient: SupabaseClient
) : LeaseRepository {

    override suspend fun getLeases(organizationId: String): AppResult<List<Lease>> {
        return try {
            val domainLeases = coroutineScope {
                val leasesDeferred = async {
                    supabaseClient.postgrest.from("leases")
                        .select { filter { eq("organization_id", organizationId) } }
                        .decodeList<LeaseDto>()
                }
                val tenantsDeferred = async {
                    supabaseClient.postgrest.from("tenants")
                        .select { filter { eq("organization_id", organizationId) } }
                        .decodeList<TenantDto>()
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

                val leasesDto     = leasesDeferred.await()
                val tenantsMap    = tenantsDeferred.await().associateBy { it.id }
                val unitsMap      = unitsDeferred.await().associateBy { it.id }
                val propertiesMap = propertiesDeferred.await().associateBy { it.id }

                leasesDto.map { dto ->
                    val tenant = tenantsMap[dto.tenantId]
                    val unit   = unitsMap[dto.unitId]
                    val prop   = unit?.let { propertiesMap[it.propertyId] }
                    dto.toDomain(
                        unitNumber   = unit?.unitNumber ?: "",
                        propertyName = prop?.name ?: "",
                        tenantName   = tenant?.fullName ?: ""
                    )
                }
            }
            AppResult.Success(domainLeases)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_leases_failed", e)
        }
    }

    override suspend fun getTenants(organizationId: String): AppResult<List<Tenant>> {
        return try {
            val tenants = supabaseClient.postgrest.from("tenants")
                .select { filter { eq("organization_id", organizationId) } }
                .decodeList<TenantDto>()
                .map { it.toDomain() }
            AppResult.Success(tenants)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_tenants_failed", e)
        }
    }

    override suspend fun createTenant(
        organizationId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant> {
        return try {
            val newId = UUID.randomUUID().toString()
            val tenantDto = TenantDto(
                id             = newId,
                organizationId = organizationId,
                fullName       = fullName,
                phone          = phone,
                nationalId     = nationalId
            )
            supabaseClient.postgrest.from("tenants").insert(tenantDto)
            AppResult.Success(tenantDto.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_tenant_failed", e)
        }
    }

    override suspend fun createAndActivateLease(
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
    ): AppResult<Unit> {
        return try {
            val params = buildJsonObject {
                put("p_org_id",       organizationId)
                put("p_unit_id",      unitId)
                put("p_tenant_id",    tenantId)
                put("p_lease_number", leaseNumber)
                put("p_start_date",   startDate.toString())
                put("p_end_date",     endDate.toString())
                put("p_total_amount", totalAmount.toDouble())
                put("p_deposit",      securityDeposit.toDouble())
                put("p_currency",     currency)
                put("p_frequency",    frequency.name)
            }
            supabaseClient.postgrest.rpc("create_and_activate_lease", params)
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: "err_create_lease_failed"
            // 23P01 = exclusion_violation (قيد GIST لمنع تداخل العقود)
            val code = if (
                msg.contains("exclude_overlapping_active_leases") ||
                msg.contains("exclusion_violation") ||
                msg.contains("23P01")
            ) "LEASE_OVERLAP" else msg
            AppResult.Error(code, e)
        }
    }

    override suspend fun getInstallmentsByLease(
        organizationId: String,
        leaseId: String
    ): AppResult<List<RentInstallment>> {
        return try {
            val installments = supabaseClient.postgrest.from("rent_installments")
                .select {
                    filter {
                        eq("organization_id", organizationId)
                        eq("lease_id",        leaseId)
                    }
                }
                .decodeList<RentInstallmentDto>()
                .sortedBy { it.installmentNumber }
                .map { it.toDomain() }
            AppResult.Success(installments)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_installments_lease_failed", e)
        }
    }

    /**
     * إنهاء العقد عبر RPC ذري (migration 013):
     * - يتحقق من الصلاحيات (ORG_ADMIN, PROPERTY_MANAGER)
     * - يحدّث العقد إلى TERMINATED مع effective_end_date = اليوم مضبوط بين start_date و end_date
     * - يلغي الأقساط المستقبلية غير المدفوعة (UNPAID و amount_paid = 0 و due_date > effective_end_date)
     * - لا يغيّر حالة الوحدة التشغيلية (لا يمسح حالة الصيانة)
     */
    override suspend fun terminateLease(
        leaseId: String,
        organizationId: String
    ): AppResult<LeaseTerminationResult> {
        return try {
            val params = buildJsonObject {
                put("p_org_id", organizationId)
                put("p_lease_id", leaseId)
            }
            val result = supabaseClient.postgrest.rpc("terminate_lease", params)
                .decodeAs<TerminateLeaseResultDto>()

            AppResult.Success(
                LeaseTerminationResult(
                    cancelledInstallments = result.cancelledInstallments,
                    remainingInstallments = 0  // RPC cancels all eligible installments atomically
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: "err_terminate_lease_failed"
            val code = when {
                msg.contains("PERMISSION_DENIED") -> "LEASE_TERMINATE_DENIED"
                msg.contains("LEASE_NOT_FOUND") -> "LEASE_NOT_FOUND"
                msg.contains("INVALID_LEASE_STATUS") -> "INVALID_LEASE_STATUS"
                msg.contains("ALREADY_TERMINATED") -> "ALREADY_TERMINATED"
                else -> msg
            }
            AppResult.Error(code, e)
        }
    }

    override suspend fun updateTenant(
        organizationId: String,
        tenantId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant> {
        return try {
            val payload = buildJsonObject {
                put("full_name", fullName)
                put("phone", phone)
                put("national_id", nationalId)
            }
            supabaseClient.postgrest.from("tenants").update(payload) {
                select()
                filter {
                    eq("id", tenantId)
                    eq("organization_id", organizationId)
                }
            }.decodeSingleOrNull<TenantDto>()
                ?.let { AppResult.Success(it.toDomain()) }
                ?: AppResult.Error("TENANT_NOT_FOUND")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_tenant_failed", e)
        }
    }
}