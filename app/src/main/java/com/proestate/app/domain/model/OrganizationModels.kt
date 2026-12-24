package com.proestate.app.domain.model

import java.time.Instant

data class Organization(
    val id: String,
    val name: String,
    val defaultCurrency: String,
    val createdAt: Instant
)

data class UserProfile(
    val id: String,
    val fullName: String,
    val phone: String,
    val preferredLocale: String,
    val fcmToken: String?
)

data class OrganizationMembership(
    val id: String,
    val organizationId: String,
    val organizationName: String,
    val defaultCurrency: String,
    val userId: String,
    val role: UserRole,
    val isActive: Boolean
)