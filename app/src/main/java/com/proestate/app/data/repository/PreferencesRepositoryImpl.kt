package com.proestate.app.data.repository

import com.proestate.app.data.local.PreferencesDataStore
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class PreferencesRepositoryImpl(
    private val preferencesDataStore: PreferencesDataStore
) : PreferencesRepository {

    override val activeOrganizationId: Flow<String?> = preferencesDataStore.activeOrganizationId
    override val activeOrganizationName: Flow<String?> = preferencesDataStore.activeOrganizationName
    override val activeUserRole: Flow<UserRole?> = preferencesDataStore.activeUserRole
    override val activeCurrency: Flow<String> = preferencesDataStore.activeCurrency

    override suspend fun saveActiveOrganization(
        orgId: String,
        orgName: String,
        role: UserRole,
        currency: String
    ) {
        preferencesDataStore.saveActiveOrganization(orgId, orgName, role, currency)
    }

    override suspend fun clearActiveSession() {
        preferencesDataStore.clearActiveSession()
    }
}