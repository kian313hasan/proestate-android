package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.DashboardSummary

interface DashboardRepository {
    suspend fun getDashboardSummary(organizationId: String): AppResult<DashboardSummary>
}