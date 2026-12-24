package com.proestate.app.domain.repository

import com.proestate.app.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val activeOrganizationId: Flow<String?>
    val activeOrganizationName: Flow<String?>
    val activeUserRole: Flow<UserRole?>
    val activeCurrency: Flow<String>

    suspend fun saveActiveOrganization(
        orgId: String,
        orgName: String,
        role: UserRole,
        currency: String
    )
    suspend fun clearActiveSession()
}