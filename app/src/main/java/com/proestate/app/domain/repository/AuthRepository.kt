package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.Organization
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.UserProfile

interface AuthRepository {
    suspend fun awaitSessionInitialization() {}
    fun getCurrentUserId(): String?
    fun isUserLoggedIn(): Boolean
    suspend fun signIn(email: String, password: String): AppResult<Unit>
    suspend fun signUp(email: String, password: String, fullName: String): AppResult<Unit>
    suspend fun sendPasswordReset(email: String): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
    suspend fun getUserProfile(): AppResult<UserProfile>
    suspend fun updateUserProfile(fullName: String, phone: String, preferredLocale: String): AppResult<UserProfile>
    suspend fun getUserOrganizations(): AppResult<List<OrganizationMembership>>
    suspend fun createOrganization(name: String, defaultCurrency: String): AppResult<Organization>
}
