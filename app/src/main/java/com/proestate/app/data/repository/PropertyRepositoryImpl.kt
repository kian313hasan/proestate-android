package com.proestate.app.data.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.data.remote.dto.CreateUnitDto
import com.proestate.app.data.remote.dto.OwnerDto
import com.proestate.app.data.remote.dto.PropertyDto
import com.proestate.app.data.remote.dto.UnitWithOccupancyDto
import com.proestate.app.data.remote.mapper.toDomain
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.repository.PropertyRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.util.UUID

class PropertyRepositoryImpl(
    private val supabaseClient: SupabaseClient
) : PropertyRepository {

    override suspend fun getProperties(organizationId: String): AppResult<List<Property>> {
        return try {
            val domainList = coroutineScope {
                val propertiesDeferred = async {
                    supabaseClient.postgrest.from("properties")
                        .select {
                            filter { eq("organization_id", organizationId) }
                        }
                        .decodeList<PropertyDto>()
                }

                val ownersDeferred = async {
                    supabaseClient.postgrest.from("owners")
                        .select {
                            filter { eq("organization_id", organizationId) }
                        }
                        .decodeList<OwnerDto>()
                        .associateBy { it.id }
                }

                val unitsDeferred = async {
                    supabaseClient.postgrest.from("units")
                        .select {
                            filter { eq("organization_id", organizationId) }
                        }
                        .decodeList<CreateUnitDto>()
                }

                val propertiesDto = propertiesDeferred.await()
                val ownersMap = ownersDeferred.await()
                val unitsCountByProperty = unitsDeferred.await().groupingBy { it.propertyId }.eachCount()

                propertiesDto.map { dto ->
                    val owner = ownersMap[dto.ownerId]
                    dto.toDomain(
                        ownerName = owner?.fullName ?: "",
                        unitsCount = unitsCountByProperty[dto.id] ?: 0
                    )
                }
            }
            AppResult.Success(domainList)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_properties_failed", e)
        }
    }

    override suspend fun getOwners(organizationId: String): AppResult<List<Owner>> {
        return try {
            val owners = supabaseClient.postgrest.from("owners")
                .select {
                    filter { eq("organization_id", organizationId) }
                }
                .decodeList<OwnerDto>()
                .map { it.toDomain() }
            AppResult.Success(owners)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_owners_failed", e)
        }
    }

    override suspend fun createOwner(
        organizationId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Owner> {
        return try {
            val newId = UUID.randomUUID().toString()
            val ownerDto = OwnerDto(
                id = newId,
                organizationId = organizationId,
                fullName = fullName,
                phone = phone,
                nationalId = nationalId
            )
            supabaseClient.postgrest.from("owners").insert(ownerDto)
            AppResult.Success(ownerDto.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_owner_failed", e)
        }
    }

    override suspend fun createProperty(
        organizationId: String,
        ownerId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Property> {
        return try {
            val newId = UUID.randomUUID().toString()
            val propertyDto = PropertyDto(
                id = newId,
                organizationId = organizationId,
                ownerId = ownerId,
                name = name,
                propertyType = type.name,
                address = address,
                city = city
            )
            supabaseClient.postgrest.from("properties").insert(propertyDto)
            AppResult.Success(propertyDto.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_property_failed", e)
        }
    }

    override suspend fun updateProperty(
        propertyId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Unit> {
        return try {
            val payload = buildJsonObject {
                put("name", name)
                put("property_type", type.name)
                put("address", address)
                put("city", city)
            }
            val updated = supabaseClient.postgrest.from("properties").update(payload) {
                select()
                filter { eq("id", propertyId) }
            }.decodeList<PropertyDto>()
            if (updated.isEmpty()) return AppResult.Error("PERMISSION_DENIED")
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_property_failed", e)
        }
    }

    override suspend fun getUnitsByProperty(
        organizationId: String,
        propertyId: String
    ): AppResult<List<UnitItem>> {
        return try {
            val units = supabaseClient.postgrest.from("units_with_occupancy")
                .select {
                    filter {
                        eq("organization_id", organizationId)
                        eq("property_id", propertyId)
                    }
                }
                .decodeList<UnitWithOccupancyDto>()
                .map { it.toDomain() }
            AppResult.Success(units)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_load_units_property_failed", e)
        }
    }

    override suspend fun createUnit(
        organizationId: String,
        propertyId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<UnitItem> {
        return try {
            val newId = UUID.randomUUID().toString()
            val unitDto = CreateUnitDto(
                id = newId,
                organizationId = organizationId,
                propertyId = propertyId,
                unitNumber = unitNumber,
                unitType = unitType.name,
                floorNumber = floor,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                areaSqm = areaSqm,
                defaultRentAmount = rentAmount.toDouble(),
                operationalStatus = UnitOperationalStatus.AVAILABLE.name
            )
            supabaseClient.postgrest.from("units").insert(unitDto)

            val domainUnit = UnitItem(
                id = newId,
                organizationId = organizationId,
                propertyId = propertyId,
                propertyName = "",
                unitNumber = unitNumber,
                unitType = unitType,
                floorNumber = floor,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                areaSqm = areaSqm,
                defaultRentAmount = rentAmount,
                operationalStatus = UnitOperationalStatus.AVAILABLE,
                computedOccupancyStatus = UnitOccupancyStatus.VACANT
            )
            AppResult.Success(domainUnit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_create_unit_failed", e)
        }
    }

    override suspend fun updateUnit(
        unitId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<Unit> {
        return try {
            val payload = buildJsonObject {
                put("unit_number", unitNumber)
                put("unit_type", unitType.name)
                put("floor_number", floor)
                put("bedrooms", bedrooms)
                put("bathrooms", bathrooms)
                put("area_sqm", areaSqm)
                put("default_rent_amount", rentAmount.toDouble())
            }
            val updated = supabaseClient.postgrest.from("units").update(payload) {
                select()
                filter { eq("id", unitId) }
            }.decodeList<CreateUnitDto>()
            if (updated.isEmpty()) return AppResult.Error("PERMISSION_DENIED")
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_unit_failed", e)
        }
    }

    override suspend fun updateUnitOperationalStatus(
        organizationId: String,
        unitId: String,
        status: UnitOperationalStatus
    ): AppResult<Unit> {
        return try {
            val updatePayload = buildJsonObject {
                put("operational_status", status.name)
            }
            val updated = supabaseClient.postgrest.from("units").update(updatePayload) {
                select()
                filter {
                    eq("id", unitId)
                    eq("organization_id", organizationId)
                }
            }.decodeList<CreateUnitDto>()
            if (updated.isEmpty()) return AppResult.Error("PERMISSION_DENIED")
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_unit_status_failed", e)
        }
    }

    override suspend fun updateOwner(
        organizationId: String,
        ownerId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Owner> {
        return try {
            val payload = buildJsonObject {
                put("full_name", fullName)
                put("phone", phone)
                put("national_id", nationalId)
            }
            val updated = supabaseClient.postgrest.from("owners").update(payload) {
                select()
                filter {
                    eq("id", ownerId)
                    eq("organization_id", organizationId)
                }
            }.decodeSingleOrNull<OwnerDto>()
                ?: return AppResult.Error("OWNER_NOT_FOUND")
            AppResult.Success(updated.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "err_update_owner_failed", e)
        }
    }
}
