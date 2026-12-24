package com.proestate.app.data.remote.mapper

import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.data.remote.dto.AuditLogDto
import com.proestate.app.data.remote.dto.ExpenseDto
import com.proestate.app.data.remote.dto.LeaseDto
import com.proestate.app.data.remote.dto.OrganizationDto
import com.proestate.app.data.remote.dto.OrganizationMembershipDto
import com.proestate.app.data.remote.dto.OwnerDto
import com.proestate.app.data.remote.dto.PaymentDto
import com.proestate.app.data.remote.dto.PropertyDto
import com.proestate.app.data.remote.dto.RentInstallmentDto
import com.proestate.app.data.remote.dto.TenantDto
import com.proestate.app.data.remote.dto.UnitWithOccupancyDto
import com.proestate.app.data.remote.dto.UserProfileDto
import com.proestate.app.domain.model.AuditAction
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.Organization
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.model.UserProfile
import com.proestate.app.domain.model.UserRole
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal
import java.time.LocalDate

fun OrganizationDto.toDomain(): Organization = Organization(
    id = id,
    name = name,
    defaultCurrency = defaultCurrency,
    createdAt = DateFormatter.parseInstant(createdAt)
)

fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    fullName = fullName,
    phone = phone,
    preferredLocale = preferredLocale,
    fcmToken = fcmToken
)

fun OrganizationMembershipDto.toDomain(
    organizationName: String = "",
    defaultCurrency: String = "USD"
): OrganizationMembership {
    val domainRole = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.READ_ONLY)
    return OrganizationMembership(
        id = id,
        organizationId = organizationId,
        organizationName = organizationName,
        defaultCurrency = defaultCurrency,
        userId = userId,
        role = domainRole,
        isActive = isActive
    )
}

fun OwnerDto.toDomain(): Owner = Owner(
    id = id,
    organizationId = organizationId,
    fullName = fullName,
    nationalId = nationalId,
    phone = phone,
    email = email,
    notes = notes
)

fun PropertyDto.toDomain(ownerName: String = "", unitsCount: Int = 0): Property = Property(
    id = id,
    organizationId = organizationId,
    ownerId = ownerId,
    ownerName = ownerName,
    name = name,
    propertyType = runCatching { PropertyType.valueOf(propertyType) }.getOrDefault(PropertyType.BUILDING),
    address = address,
    city = city,
    notes = notes,
    totalUnitsCount = unitsCount
)

fun UnitWithOccupancyDto.toDomain(): UnitItem = UnitItem(
    id = id,
    organizationId = organizationId,
    propertyId = propertyId,
    propertyName = propertyName,
    unitNumber = unitNumber,
    unitType = runCatching { UnitType.valueOf(unitType) }.getOrDefault(UnitType.RESIDENTIAL),
    floorNumber = floorNumber,
    bedrooms = bedrooms,
    bathrooms = bathrooms,
    areaSqm = areaSqm,
    defaultRentAmount = BigDecimal.valueOf(defaultRentAmount),
    operationalStatus = runCatching { UnitOperationalStatus.valueOf(operationalStatus) }.getOrDefault(UnitOperationalStatus.AVAILABLE),
    computedOccupancyStatus = runCatching { UnitOccupancyStatus.valueOf(computedOccupancyStatus) }.getOrDefault(UnitOccupancyStatus.VACANT)
)

fun TenantDto.toDomain(): Tenant = Tenant(
    id = id,
    organizationId = organizationId,
    fullName = fullName,
    nationalId = nationalId,
    phone = phone,
    email = email,
    emergencyContact = emergencyContact
)

fun LeaseDto.toDomain(
    unitNumber: String = "",
    propertyName: String = "",
    tenantName: String = ""
): Lease = Lease(
    id = id,
    organizationId = organizationId,
    unitId = unitId,
    unitNumber = unitNumber,
    propertyName = propertyName,
    tenantId = tenantId,
    tenantName = tenantName,
    leaseNumber = leaseNumber,
    startDate = runCatching { LocalDate.parse(startDate) }.getOrDefault(LocalDate.now()),
    endDate = runCatching { LocalDate.parse(endDate) }.getOrDefault(LocalDate.now().plusYears(1)),
    effectiveEndDate = runCatching { LocalDate.parse(effectiveEndDate) }.getOrDefault(LocalDate.now().plusYears(1)),
    totalContractAmount = BigDecimal.valueOf(totalContractAmount),
    securityDeposit = BigDecimal.valueOf(securityDeposit),
    currencyCode = currencyCode,
    paymentFrequency = runCatching { PaymentFrequency.valueOf(paymentFrequency) }.getOrDefault(PaymentFrequency.MONTHLY),
    status = runCatching { LeaseStatus.valueOf(status) }.getOrDefault(LeaseStatus.ACTIVE)
)

fun RentInstallmentDto.toDomain(leaseNumber: String = ""): RentInstallment = RentInstallment(
    id = id,
    organizationId = organizationId,
    leaseId = leaseId,
    leaseNumber = leaseNumber,
    installmentNumber = installmentNumber,
    dueDate = runCatching { LocalDate.parse(dueDate) }.getOrDefault(LocalDate.now()),
    amountDue = BigDecimal.valueOf(amountDue),
    amountPaid = BigDecimal.valueOf(amountPaid),
    currencyCode = currencyCode,
    status = runCatching { InstallmentStatus.valueOf(status) }.getOrDefault(InstallmentStatus.UNPAID)
)

fun PaymentDto.toDomain(leaseNumber: String = ""): PaymentTransaction = PaymentTransaction(
    id = id,
    organizationId = organizationId,
    leaseId = leaseId,
    installmentId = "",
    receiptNumber = referenceNumber,
    amount = BigDecimal.valueOf(amount),
    paymentDate = runCatching { LocalDate.parse(paymentDate) }.getOrDefault(LocalDate.now()),
    paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
    status = status,
    notes = "",
    leaseNumber = leaseNumber,
    voidReason = voidReason
)

fun ExpenseDto.toDomain(propertyName: String = "", unitNumber: String = ""): Expense = Expense(
    id = id,
    organizationId = organizationId,
    propertyId = propertyId,
    propertyName = propertyName,
    unitId = unitId,
    unitNumber = unitNumber,
    category = runCatching { ExpenseCategory.valueOf(category) }.getOrDefault(ExpenseCategory.MAINTENANCE),
    amount = BigDecimal.valueOf(amount),
    expenseDate = runCatching { LocalDate.parse(expenseDate) }.getOrDefault(LocalDate.now()),
    description = description
)

fun AuditLogDto.toDomain(): AuditLogItem = AuditLogItem(
    id = id,
    organizationId = organizationId,
    actorUserId = actorUserId.orEmpty(),
    actorName = actorName.ifBlank { "System" },
    action = runCatching { AuditAction.valueOf(action) }.getOrDefault(AuditAction.UPDATE),
    tableName = tableName,
    recordId = recordId,
    details = summarizeAuditPayload(oldValues, newValues),
    createdAt = DateFormatter.parseInstant(createdAt)
)

private fun JsonObject?.str(key: String): String? =
    this?.get(key)?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }?.takeIf { it.isNotBlank() && it != "null" }

private fun summarizeAuditPayload(oldValues: JsonObject?, newValues: JsonObject?): String {
    val parts = mutableListOf<String>()
    val label = newValues.str("lease_number")
        ?: newValues.str("reference_number")
        ?: newValues.str("title")
        ?: newValues.str("category")
        ?: oldValues.str("lease_number")
        ?: oldValues.str("reference_number")
    if (label != null) parts += "#$label"

    val oldStatus = oldValues.str("status")
    val newStatus = newValues.str("status")
    if (oldStatus != null && newStatus != null && oldStatus != newStatus) {
        parts += "$oldStatus → $newStatus"
    } else if (newStatus != null) {
        parts += newStatus
    }

    val amount = newValues.str("amount") ?: newValues.str("total_contract_amount")
    val currency = newValues.str("currency_code")
    if (amount != null) {
        val parsed = amount.toBigDecimalOrNull()
        parts += if (parsed != null) {
            CurrencyFormatter.format(parsed, currency.orEmpty())
        } else if (currency != null) {
            "$amount $currency"
        } else {
            amount
        }
    }

    val voidReason = newValues.str("void_reason")
    if (voidReason != null) parts += voidReason

    return parts.joinToString(" • ")
}
