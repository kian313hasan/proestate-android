package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.data.remote.dto.AuditLogDto
import com.proestate.app.data.remote.dto.MaintenanceRequestDto
import com.proestate.app.data.remote.dto.NotificationDto
import com.proestate.app.data.remote.dto.TenantDto
import com.proestate.app.data.remote.dto.UnitWithOccupancyDto
import com.proestate.app.data.remote.mapper.toDomain
import com.proestate.app.domain.model.AppNotification
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.repository.OperationsRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal

@Serializable
private data class CreateMaintenanceRequestDto(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("unit_id") val unitId: String,
    @SerialName("tenant_id") val tenantId: String? = null,
    val title: String,
    val description: String,
    val priority: String,
    val status: String = "OPEN"
)

class OperationsRepositoryImpl(private val supabaseClient: SupabaseClient) : OperationsRepository {

    override suspend fun getNotifications(orgId: String): AppResult<List<AppNotification>> {
        return try {
            try {
                val params = buildJsonObject { put("p_org_id", orgId) }
                supabaseClient.postgrest.rpc("generate_due_notifications", params)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal: still show existing notifications
            }

            val dtos = supabaseClient.postgrest.from("notifications")
                .select {
                    filter { eq("organization_id", orgId) }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }
                .decodeList<NotificationDto>()
            val notifications = dtos.map { dto ->
                AppNotification(
                    id = dto.id,
                    organizationId = dto.organizationId,
                    userId = dto.userId,
                    title = dto.title,
                    body = dto.body,
                    notificationType = dto.notificationType,
                    referenceId = dto.referenceId,
                    dedupKey = dto.dedupKey,
                    isRead = dto.isRead,
                    createdAt = DateFormatter.parseInstant(dto.createdAt)
                )
            }
            AppResult.Success(notifications)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_notifications_failed", e)
        }
    }

    override suspend fun markNotificationAsRead(notificationId: String): AppResult<Unit> {
        return try {
            val payload = buildJsonObject { put("is_read", true) }
            val updated = supabaseClient.postgrest.from("notifications").update(payload) {
                select()
                filter { eq("id", notificationId) }
            }.decodeList<NotificationDto>()
            if (updated.isEmpty()) return AppResult.Error("PERMISSION_DENIED")
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_mark_notification_read_failed", e)
        }
    }

    override suspend fun getMaintenanceRequests(orgId: String): AppResult<List<MaintenanceRequest>> {
        return try {
            val requests = coroutineScope {
                val requestsDeferred = async {
                    supabaseClient.postgrest.from("maintenance_requests")
                        .select {
                            filter { eq("organization_id", orgId) }
                            order("created_at", Order.DESCENDING)
                        }
                        .decodeList<MaintenanceRequestDto>()
                }
                val unitsDeferred = async {
                    try {
                        supabaseClient.postgrest.from("units_with_occupancy")
                            .select { filter { eq("organization_id", orgId) } }
                            .decodeList<UnitWithOccupancyDto>()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                val tenantsDeferred = async {
                    try {
                        supabaseClient.postgrest.from("tenants")
                            .select { filter { eq("organization_id", orgId) } }
                            .decodeList<TenantDto>()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                val dtos = requestsDeferred.await()
                val unitsMap = unitsDeferred.await().associateBy { it.id }
                val tenantsMap = tenantsDeferred.await().associateBy { it.id }

                dtos.map { dto ->
                    val unit = unitsMap[dto.unitId]
                    val tenant = dto.tenantId?.let { tenantsMap[it] }
                    MaintenanceRequest(
                        id = dto.id,
                        organizationId = dto.organizationId,
                        unitId = dto.unitId,
                        unitNumber = unit?.unitNumber ?: "",
                        propertyName = unit?.propertyName ?: "",
                        tenantId = dto.tenantId,
                        tenantName = tenant?.fullName,
                        title = dto.title,
                        description = dto.description,
                        priority = parsePriority(dto.priority),
                        status = parseStatus(dto.status),
                        assignedTo = dto.assignedTo,
                        estimatedCost = BigDecimal.valueOf(dto.estimatedCost),
                        actualCost = BigDecimal.valueOf(dto.actualCost),
                        createdAt = DateFormatter.parseInstant(dto.createdAt)
                    )
                }
            }
            AppResult.Success(requests)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_maintenance_failed", e)
        }
    }

    override suspend fun createMaintenanceRequest(
        orgId: String,
        unitId: String,
        tenantId: String?,
        title: String,
        description: String,
        priority: MaintenancePriority
    ): AppResult<Unit> {
        return try {
            val dto = CreateMaintenanceRequestDto(
                organizationId = orgId,
                unitId = unitId,
                tenantId = tenantId,
                title = title,
                description = description,
                priority = priority.name,
                status = "OPEN"
            )
            supabaseClient.postgrest.from("maintenance_requests").insert(dto)
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_maintenance_failed", e)
        }
    }

    override suspend fun updateMaintenanceStatus(
        requestId: String,
        orgId: String,
        newStatus: MaintenanceStatus
    ): AppResult<Unit> {
        return try {
            val payload = buildJsonObject {
                put("status", newStatus.name)
            }
            val updated = supabaseClient.postgrest.from("maintenance_requests").update(payload) {
                select()
                filter {
                    eq("id", requestId)
                    eq("organization_id", orgId)
                }
            }.decodeList<MaintenanceRequestDto>()
            if (updated.isEmpty()) return AppResult.Error("PERMISSION_DENIED")
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_maintenance_failed", e)
        }
    }

    override suspend fun getAuditLogs(orgId: String): AppResult<List<AuditLogItem>> {
        return try {
            val logs = supabaseClient.postgrest.from("audit_logs")
                .select {
                    filter { eq("organization_id", orgId) }
                    order("created_at", Order.DESCENDING)
                    limit(100)
                }
                .decodeList<AuditLogDto>()
                .map { it.toDomain() }
            AppResult.Success(logs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_generic", e)
        }
    }

    private fun parsePriority(value: String): MaintenancePriority {
        return try {
            MaintenancePriority.valueOf(value.uppercase())
        } catch (e: Exception) {
            MaintenancePriority.MEDIUM
        }
    }

    private fun parseStatus(value: String): MaintenanceStatus {
        return try {
            MaintenanceStatus.valueOf(value.uppercase())
        } catch (e: Exception) {
            MaintenanceStatus.OPEN
        }
    }
}
