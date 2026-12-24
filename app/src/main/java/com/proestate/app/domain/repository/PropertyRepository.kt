package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import java.math.BigDecimal

interface PropertyRepository {
    suspend fun getProperties(organizationId: String): AppResult<List<Property>>
    suspend fun getOwners(organizationId: String): AppResult<List<Owner>>
    suspend fun createOwner(organizationId: String, fullName: String, phone: String, nationalId: String): AppResult<Owner>
    suspend fun createProperty(
        organizationId: String,
        ownerId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Property>
    suspend fun updateProperty(
        propertyId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Unit>
    suspend fun getUnitsByProperty(organizationId: String, propertyId: String): AppResult<List<UnitItem>>
    suspend fun createUnit(
        organizationId: String,
        propertyId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<UnitItem>
    suspend fun updateUnit(
        unitId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<Unit>
    suspend fun updateUnitOperationalStatus(
        organizationId: String,
        unitId: String,
        status: UnitOperationalStatus
    ): AppResult<Unit>

    suspend fun updateOwner(
        organizationId: String,
        ownerId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Owner>
}