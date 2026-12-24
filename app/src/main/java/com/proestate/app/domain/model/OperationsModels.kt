package com.proestate.app.domain.model

import java.math.BigDecimal
import java.time.Instant

data class MaintenanceRequest(
    val id: String,
    val organizationId: String,
    val unitId: String,
    val unitNumber: String,
    val propertyName: String,
    val tenantId: String?,
    val tenantName: String?,
    val title: String,
    val description: String,
    val priority: MaintenancePriority,
    val status: MaintenanceStatus,
    val assignedTo: String?,
    val estimatedCost: BigDecimal,
    val actualCost: BigDecimal,
    val createdAt: Instant
)

data class AttachmentMeta(
    val id: String,
    val organizationId: String,
    val entityType: EntityType,
    val entityId: String,
    val filePath: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val uploadedBy: String,
    val createdAt: Instant
)

data class AppNotification(
    val id: String,
    val organizationId: String,
    val userId: String,
    val title: String,
    val body: String,
    val notificationType: String,
    val referenceId: String?,
    val dedupKey: String,
    val isRead: Boolean,
    val createdAt: Instant
)

data class AuditLogItem(
    val id: String,
    val organizationId: String,
    val actorUserId: String,
    val actorName: String,
    val action: AuditAction,
    val tableName: String,
    val recordId: String,
    val details: String,
    val createdAt: Instant
)