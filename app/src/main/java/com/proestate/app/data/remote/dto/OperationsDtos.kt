package com.proestate.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class NotificationDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val body: String,
    @SerialName("notification_type") val notificationType: String,
    @SerialName("reference_id") val referenceId: String? = null,
    @SerialName("dedup_key") val dedupKey: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class MaintenanceRequestDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("unit_id") val unitId: String,
    @SerialName("tenant_id") val tenantId: String? = null,
    val title: String,
    val description: String = "",
    val priority: String,
    val status: String,
    @SerialName("assigned_to") val assignedTo: String? = null,
    @SerialName("estimated_cost") val estimatedCost: Double = 0.0,
    @SerialName("actual_cost") val actualCost: Double = 0.0,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class AuditLogDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("actor_user_id") val actorUserId: String? = null,
    @SerialName("actor_name") val actorName: String = "System",
    val action: String,
    @SerialName("table_name") val tableName: String,
    @SerialName("record_id") val recordId: String,
    @SerialName("old_values") val oldValues: JsonObject? = null,
    @SerialName("new_values") val newValues: JsonObject? = null,
    @SerialName("created_at") val createdAt: String
)
