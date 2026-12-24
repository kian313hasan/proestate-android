package com.proestate.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OwnerDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("national_id") val nationalId: String = "",
    @SerialName("phone") val phone: String = "",
    @SerialName("email") val email: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class PropertyDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("name") val name: String,
    @SerialName("property_type") val propertyType: String = "BUILDING",
    @SerialName("address") val address: String = "",
    @SerialName("city") val city: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class UnitWithOccupancyDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("property_name") val propertyName: String = "",
    @SerialName("unit_number") val unitNumber: String,
    @SerialName("unit_type") val unitType: String = "RESIDENTIAL",
    @SerialName("floor_number") val floorNumber: Int = 0,
    @SerialName("bedrooms") val bedrooms: Int = 1,
    @SerialName("bathrooms") val bathrooms: Int = 1,
    @SerialName("area_sqm") val areaSqm: Double = 0.0,
    @SerialName("default_rent_amount") val defaultRentAmount: Double = 0.0,
    @SerialName("operational_status") val operationalStatus: String = "AVAILABLE",
    @SerialName("computed_occupancy_status") val computedOccupancyStatus: String = "VACANT"
)

@Serializable
data class CreateUnitDto(
    @SerialName("id") val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("unit_number") val unitNumber: String,
    @SerialName("unit_type") val unitType: String = "RESIDENTIAL",
    @SerialName("floor_number") val floorNumber: Int = 0,
    @SerialName("bedrooms") val bedrooms: Int = 1,
    @SerialName("bathrooms") val bathrooms: Int = 1,
    @SerialName("area_sqm") val areaSqm: Double = 0.0,
    @SerialName("default_rent_amount") val defaultRentAmount: Double = 0.0,
    @SerialName("operational_status") val operationalStatus: String = "AVAILABLE"
)