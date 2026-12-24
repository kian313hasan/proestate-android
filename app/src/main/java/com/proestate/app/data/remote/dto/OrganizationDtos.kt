package com.proestate.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrganizationDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("default_currency") val defaultCurrency: String = "USD",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class UserProfileDto(
    @SerialName("id") val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("phone") val phone: String = "",
    @SerialName("preferred_locale") val preferredLocale: String = "ar",
    @SerialName("fcm_token") val fcmToken: String? = null
)

@Serializable
data class OrganizationMembershipDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("role") val role: String,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class CreateOrganizationResultDto(
    @SerialName("success") val success: Boolean,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("name") val name: String,
    @SerialName("default_currency") val defaultCurrency: String,
    @SerialName("membership_id") val membershipId: String,
    @SerialName("role") val role: String,
    @SerialName("created_at") val createdAt: String
)