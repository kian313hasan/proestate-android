package com.proestate.app.domain.model

import java.math.BigDecimal

data class Owner(
    val id: String,
    val organizationId: String,
    val fullName: String,
    val nationalId: String,
    val phone: String,
    val email: String,
    val notes: String
)

data class Property(
    val id: String,
    val organizationId: String,
    val ownerId: String,
    val ownerName: String,
    val name: String,
    val propertyType: PropertyType,
    val address: String,
    val city: String,
    val notes: String,
    val totalUnitsCount: Int = 0
)

data class UnitItem(
    val id: String,
    val organizationId: String,
    val propertyId: String,
    val propertyName: String,
    val unitNumber: String,
    val unitType: UnitType,
    val floorNumber: Int,
    val bedrooms: Int,
    val bathrooms: Int,
    val areaSqm: Double,
    val defaultRentAmount: BigDecimal,
    val operationalStatus: UnitOperationalStatus,
    val computedOccupancyStatus: UnitOccupancyStatus
)