package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.AppNotification
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus

interface OperationsRepository {
    suspend fun getNotifications(orgId: String): AppResult<List<AppNotification>>
    suspend fun markNotificationAsRead(notificationId: String): AppResult<Unit>
    suspend fun getMaintenanceRequests(orgId: String): AppResult<List<MaintenanceRequest>>
    suspend fun createMaintenanceRequest(
        orgId: String,
        unitId: String,
        tenantId: String?,
        title: String,
        description: String,
        priority: MaintenancePriority
    ): AppResult<Unit>
    suspend fun updateMaintenanceStatus(
        requestId: String,
        orgId: String,
        newStatus: MaintenanceStatus
    ): AppResult<Unit>
    suspend fun getAuditLogs(orgId: String): AppResult<List<AuditLogItem>> = AppResult.Success(emptyList())
}
