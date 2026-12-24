package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.data.remote.dto.CreateOrganizationResultDto
import com.proestate.app.data.remote.dto.OrganizationDto
import com.proestate.app.data.remote.dto.OrganizationMembershipDto
import com.proestate.app.data.remote.dto.UserProfileDto
import com.proestate.app.data.remote.mapper.toDomain
import com.proestate.app.domain.model.Organization
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.UserProfile
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.repository.AuthRepository
import com.proestate.app.domain.repository.PreferencesRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepositoryImpl(
    private val supabaseClient: SupabaseClient,
    private val preferencesRepository: PreferencesRepository
) : AuthRepository {

    override suspend fun awaitSessionInitialization() {
        runCatching { supabaseClient.auth.awaitInitialization() }
    }

    override fun getCurrentUserId(): String? {
        return supabaseClient.auth.currentUserOrNull()?.id
    }

    override fun isUserLoggedIn(): Boolean {
        return supabaseClient.auth.currentSessionOrNull() != null
    }

    override suspend fun signIn(email: String, password: String): AppResult<Unit> {
        return try {
            supabaseClient.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Sign-in failed", e)
        }
    }

    override suspend fun signUp(email: String, password: String, fullName: String): AppResult<Unit> {
        return try {
            supabaseClient.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }

            val userId = getCurrentUserId()
            if (userId != null) {
                val profileDto = UserProfileDto(
                    id = userId,
                    fullName = fullName,
                    phone = "",
                    preferredLocale = "ar"
                )
                supabaseClient.postgrest.from("user_profiles").upsert(profileDto)
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_registration_failed", e)
        }
    }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> {
        return try {
            supabaseClient.auth.resetPasswordForEmail(email)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_send_reset_email_failed", e)
        }
    }

    override suspend fun signOut(): AppResult<Unit> {
        return try {
            supabaseClient.auth.signOut()
            preferencesRepository.clearActiveSession()
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_signout_failed", e)
        }
    }

    override suspend fun getUserProfile(): AppResult<UserProfile> {
        val userId = getCurrentUserId() ?: return AppResult.Error("err_no_auth_user")
        return try {
            val profile = supabaseClient.postgrest.from("user_profiles")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeSingleOrNull<UserProfileDto>()

            if (profile != null) {
                AppResult.Success(profile.toDomain())
            } else {
                AppResult.Error("err_profile_not_found")
            }
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_fetch_profile_failed", e)
        }
    }

    override suspend fun updateUserProfile(
        fullName: String,
        phone: String,
        preferredLocale: String
    ): AppResult<UserProfile> {
        val userId = getCurrentUserId() ?: return AppResult.Error("err_no_auth_user")
        return try {
            val updatedDto = UserProfileDto(
                id = userId,
                fullName = fullName,
                phone = phone,
                preferredLocale = preferredLocale
            )
            supabaseClient.postgrest.from("user_profiles")
                .upsert(updatedDto)

            AppResult.Success(updatedDto.toDomain())
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_profile_failed", e)
        }
    }

    override suspend fun getUserOrganizations(): AppResult<List<OrganizationMembership>> {
        val userId = getCurrentUserId() ?: return AppResult.Error("err_no_auth_user")
        return try {
            val memberships = supabaseClient.postgrest.from("organization_memberships")
                .select {
                    filter {
                        eq("user_id", userId)
                        eq("is_active", true)
                    }
                }
                .decodeList<OrganizationMembershipDto>()

            if (memberships.isEmpty()) {
                return AppResult.Success(emptyList())
            }

            val orgIds = memberships.map { it.organizationId }
            val orgs = supabaseClient.postgrest.from("organizations")
                .select {
                    filter {
                        isIn("id", orgIds)
                    }
                }
                .decodeList<OrganizationDto>()
                .associateBy { it.id }

            val result = memberships.map { m ->
                val org = orgs[m.organizationId]
                m.toDomain(
                    organizationName = org?.name ?: "",
                    defaultCurrency = org?.defaultCurrency ?: "USD"
                )
            }
            AppResult.Success(result)
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_orgs_failed", e)
        }
    }

    override suspend fun createOrganization(name: String, defaultCurrency: String): AppResult<Organization> {
        return try {
            val params = buildJsonObject {
                put("p_name", name.trim())
                put("p_default_currency", defaultCurrency.uppercase().trim())
            }
            val result = supabaseClient.postgrest.rpc("create_organization_with_admin", params)
                .decodeAs<CreateOrganizationResultDto>()

            preferencesRepository.saveActiveOrganization(
                orgId = result.organizationId,
                orgName = result.name,
                role = UserRole.ORG_ADMIN,
                currency = result.defaultCurrency
            )

            AppResult.Success(
                Organization(
                    id = result.organizationId,
                    name = result.name,
                    defaultCurrency = result.defaultCurrency,
                    createdAt = DateFormatter.parseInstant(result.createdAt)
                )
            )
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_org_failed", e)
        }
    }
}
