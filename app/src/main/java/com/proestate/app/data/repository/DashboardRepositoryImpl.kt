package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.data.remote.dto.DashboardSummaryDto
import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.domain.repository.DashboardRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class DashboardRepositoryImpl(
    private val supabaseClient: SupabaseClient
) : DashboardRepository {

    override suspend fun getDashboardSummary(organizationId: String): AppResult<DashboardSummary> {
        return try {
            val params = buildJsonObject {
                put("p_org_id", organizationId)
            }
            val dto = supabaseClient.postgrest.rpc("get_dashboard_summary", params)
                .decodeAs<DashboardSummaryDto>()

            AppResult.Success(dto.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_dashboard_failed", e)
        }
    }
}