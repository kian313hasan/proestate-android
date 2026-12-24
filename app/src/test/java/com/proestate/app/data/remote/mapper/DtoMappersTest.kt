package com.proestate.app.data.remote.mapper

import com.proestate.app.data.remote.dto.AuditLogDto
import com.proestate.app.data.remote.dto.DashboardSummaryDto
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
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class DtoMappersTest {

    @Test
    fun testOrganizationDtoToDomainMapsAllFields() {
        val dto = OrganizationDto(
            id = "org-1",
            name = "Test Org",
            defaultCurrency = "USD",
            createdAt = "2024-01-01T00:00:00Z"
        )
        val domain = dto.toDomain()

        assertEquals("org-1", domain.id)
        assertEquals("Test Org", domain.name)
        assertEquals("USD", domain.defaultCurrency)
        assertEquals(Instant.parse("2024-01-01T00:00:00Z"), domain.createdAt)
    }

    @Test
    fun testOrganizationDtoToDomainHandlesNullCreatedAt() {
        val dto = OrganizationDto(
            id = "org-1",
            name = "Test Org",
            defaultCurrency = "USD",
            createdAt = null
        )
        val domain = dto.toDomain()

        assertNotNull(domain.createdAt)
    }

    @Test
    fun testUserProfileDtoToDomainMapsAllFields() {
        val dto = UserProfileDto(
            id = "user-1",
            fullName = "Test User",
            phone = "+963999999999",
            preferredLocale = "en",
            fcmToken = "token123"
        )
        val domain = dto.toDomain()

        assertEquals("user-1", domain.id)
        assertEquals("Test User", domain.fullName)
        assertEquals("+963999999999", domain.phone)
        assertEquals("en", domain.preferredLocale)
        assertEquals("token123", domain.fcmToken)
    }

    @Test
    fun testOrganizationMembershipDtoToDomainMapsRoleWithFallback() {
        val dto = OrganizationMembershipDto(
            id = "mem-1",
            organizationId = "org-1",
            userId = "user-1",
            role = "ORG_ADMIN",
            isActive = true
        )
        val domain = dto.toDomain("Test Org", "USD")

        assertEquals("mem-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("Test Org", domain.organizationName)
        assertEquals("USD", domain.defaultCurrency)
        assertEquals("user-1", domain.userId)
        assertEquals(UserRole.ORG_ADMIN, domain.role)
        assertEquals(true, domain.isActive)
    }

    @Test
    fun testOrganizationMembershipDtoToDomainFallbackToReadOnlyForInvalidRole() {
        val dto = OrganizationMembershipDto(
            id = "mem-1",
            organizationId = "org-1",
            userId = "user-1",
            role = "INVALID_ROLE",
            isActive = true
        )
        val domain = dto.toDomain()

        assertEquals(UserRole.READ_ONLY, domain.role)
    }

    @Test
    fun testOwnerDtoToDomainMapsAllFields() {
        val dto = OwnerDto(
            id = "owner-1",
            organizationId = "org-1",
            fullName = "John Owner",
            nationalId = "123456789",
            phone = "+963999999999",
            email = "john@example.com",
            notes = "Test notes"
        )
        val domain = dto.toDomain()

        assertEquals("owner-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("John Owner", domain.fullName)
        assertEquals("123456789", domain.nationalId)
        assertEquals("+963999999999", domain.phone)
        assertEquals("john@example.com", domain.email)
        assertEquals("Test notes", domain.notes)
    }

    @Test
    fun testPropertyDtoToDomainMapsPropertyTypeWithFallback() {
        val dto = PropertyDto(
            id = "prop-1",
            organizationId = "org-1",
            ownerId = "owner-1",
            name = "Test Property",
            propertyType = "BUILDING",
            address = "123 St",
            city = "City",
            notes = "Notes"
        )
        val domain = dto.toDomain("Owner Name", 5)

        assertEquals("prop-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("owner-1", domain.ownerId)
        assertEquals("Owner Name", domain.ownerName)
        assertEquals("Test Property", domain.name)
        assertEquals(PropertyType.BUILDING, domain.propertyType)
        assertEquals("123 St", domain.address)
        assertEquals("City", domain.city)
        assertEquals("Notes", domain.notes)
        assertEquals(5, domain.totalUnitsCount)
    }

    @Test
    fun testPropertyDtoToDomainFallbackToBuildingForInvalidType() {
        val dto = PropertyDto(
            id = "prop-1",
            organizationId = "org-1",
            ownerId = "owner-1",
            name = "Test Property",
            propertyType = "INVALID",
            address = "123 St",
            city = "City",
            notes = "Notes"
        )
        val domain = dto.toDomain()

        assertEquals(PropertyType.BUILDING, domain.propertyType)
    }

    @Test
    fun testUnitWithOccupancyDtoToDomainMapsAllFieldsWithEnums() {
        val dto = UnitWithOccupancyDto(
            id = "unit-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            propertyName = "Property A",
            unitNumber = "101",
            unitType = "RESIDENTIAL",
            floorNumber = 1,
            bedrooms = 2,
            bathrooms = 1,
            areaSqm = 100.0,
            defaultRentAmount = 1000.0,
            operationalStatus = "AVAILABLE",
            computedOccupancyStatus = "VACANT"
        )
        val domain = dto.toDomain()

        assertEquals("unit-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("prop-1", domain.propertyId)
        assertEquals("Property A", domain.propertyName)
        assertEquals("101", domain.unitNumber)
        assertEquals(UnitType.RESIDENTIAL, domain.unitType)
        assertEquals(1, domain.floorNumber)
        assertEquals(2, domain.bedrooms)
        assertEquals(1, domain.bathrooms)
        assertEquals(100.0, domain.areaSqm, 0.001)
        assertEquals(BigDecimal("1000.0"), domain.defaultRentAmount)
        assertEquals(UnitOperationalStatus.AVAILABLE, domain.operationalStatus)
        assertEquals(UnitOccupancyStatus.VACANT, domain.computedOccupancyStatus)
    }

    @Test
    fun testTenantDtoToDomainMapsAllFields() {
        val dto = TenantDto(
            id = "tenant-1",
            organizationId = "org-1",
            fullName = "John Tenant",
            nationalId = "987654321",
            phone = "+963988888888",
            email = "john@example.com",
            emergencyContact = "Jane +963977777777"
        )
        val domain = dto.toDomain()

        assertEquals("tenant-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("John Tenant", domain.fullName)
        assertEquals("987654321", domain.nationalId)
        assertEquals("+963988888888", domain.phone)
        assertEquals("john@example.com", domain.email)
        assertEquals("Jane +963977777777", domain.emergencyContact)
    }

    @Test
    fun testLeaseDtoToDomainMapsAllFieldsWithEnumsAndDates() {
        val dto = LeaseDto(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            tenantId = "tenant-1",
            leaseNumber = "LEASE-001",
            startDate = "2024-01-01",
            endDate = "2025-01-01",
            effectiveEndDate = "2025-01-01",
            totalContractAmount = 12000.0,
            securityDeposit = 1000.0,
            currencyCode = "USD",
            paymentFrequency = "MONTHLY",
            status = "ACTIVE"
        )
        val domain = dto.toDomain("101", "Property A", "John Tenant")

        assertEquals("lease-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("unit-1", domain.unitId)
        assertEquals("101", domain.unitNumber)
        assertEquals("Property A", domain.propertyName)
        assertEquals("tenant-1", domain.tenantId)
        assertEquals("John Tenant", domain.tenantName)
        assertEquals("LEASE-001", domain.leaseNumber)
        assertEquals(LocalDate.parse("2024-01-01"), domain.startDate)
        assertEquals(LocalDate.parse("2025-01-01"), domain.endDate)
        assertEquals(LocalDate.parse("2025-01-01"), domain.effectiveEndDate)
        assertEquals(BigDecimal("12000.0"), domain.totalContractAmount)
        assertEquals(BigDecimal("1000.0"), domain.securityDeposit)
        assertEquals("USD", domain.currencyCode)
        assertEquals(PaymentFrequency.MONTHLY, domain.paymentFrequency)
        assertEquals(LeaseStatus.ACTIVE, domain.status)
    }

    @Test
    fun testLeaseDtoToDomainFallbackToDefaultsForInvalidValues() {
        val dto = LeaseDto(
            id = "lease-1",
            organizationId = "org-1",
            unitId = "unit-1",
            tenantId = "tenant-1",
            leaseNumber = "LEASE-001",
            startDate = "invalid-date",
            endDate = "invalid-date",
            effectiveEndDate = "invalid-date",
            totalContractAmount = 12000.0,
            securityDeposit = 1000.0,
            currencyCode = "USD",
            paymentFrequency = "INVALID",
            status = "INVALID"
        )
        val domain = dto.toDomain()

        assertEquals(LocalDate.now(), domain.startDate)
        assertEquals(LocalDate.now().plusYears(1), domain.endDate)
        assertEquals(LocalDate.now().plusYears(1), domain.effectiveEndDate)
        assertEquals(PaymentFrequency.MONTHLY, domain.paymentFrequency)
        assertEquals(LeaseStatus.ACTIVE, domain.status)
    }

    @Test
    fun testRentInstallmentDtoToDomainMapsAllFields() {
        val dto = RentInstallmentDto(
            id = "inst-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            installmentNumber = 1,
            dueDate = "2024-02-01",
            amountDue = 1000.0,
            amountPaid = 0.0,
            currencyCode = "USD",
            status = "UNPAID"
        )
        val domain = dto.toDomain("LEASE-001")

        assertEquals("inst-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("lease-1", domain.leaseId)
        assertEquals("LEASE-001", domain.leaseNumber)
        assertEquals(1, domain.installmentNumber)
        assertEquals(LocalDate.parse("2024-02-01"), domain.dueDate)
        assertEquals(BigDecimal("1000.0"), domain.amountDue)
        assertEquals(BigDecimal("0.0"), domain.amountPaid)
        assertEquals("USD", domain.currencyCode)
        assertEquals(InstallmentStatus.UNPAID, domain.status)
    }

    @Test
    fun testPaymentDtoToDomainMapsAllFields() {
        val dto = PaymentDto(
            id = "pay-1",
            organizationId = "org-1",
            leaseId = "lease-1",
            tenantId = "tenant-1",
            amount = 1000.0,
            currencyCode = "USD",
            paymentDate = "2024-02-01",
            paymentMethod = "CASH",
            referenceNumber = "REC-001",
            idempotencyKey = "idem-1",
            status = "POSTED",
            recordedBy = "user-1"
        )
        val domain = dto.toDomain("LEASE-001")

        assertEquals("pay-1", domain.id)
        assertEquals("org-1", domain.organizationId)
        assertEquals("lease-1", domain.leaseId)
        assertEquals("", domain.installmentId)
        assertEquals("REC-001", domain.receiptNumber)
        assertEquals(BigDecimal("1000.0"), domain.amount)
        assertEquals(LocalDate.parse("2024-02-01"), domain.paymentDate)
        assertEquals(PaymentMethod.CASH, domain.paymentMethod)
        assertEquals("POSTED", domain.status)
        assertEquals("", domain.notes)
    }

    @Test
    fun testExpenseDtoToDomainMapsFractionalAmountNullableUnitAndFallbacks() {
        val dto = ExpenseDto(
            id = "exp-1",
            organizationId = "org-1",
            propertyId = "prop-1",
            unitId = null,
            category = "UTILITIES",
            amount = 125.75,
            currencyCode = "USD",
            expenseDate = "2026-04-10",
            description = "Water bill"
        )
        val domain = dto.toDomain(propertyName = "Tower A", unitNumber = "")

        assertEquals("exp-1", domain.id)
        assertEquals("prop-1", domain.propertyId)
        assertEquals("Tower A", domain.propertyName)
        assertEquals(null, domain.unitId)
        assertEquals("", domain.unitNumber)
        assertEquals(ExpenseCategory.UTILITIES, domain.category)
        assertEquals(0, BigDecimal("125.75").compareTo(domain.amount))
        assertEquals(LocalDate.parse("2026-04-10"), domain.expenseDate)
        assertEquals("Water bill", domain.description)

        val invalid = dto.copy(category = "UNKNOWN_CAT", expenseDate = "bad-date").toDomain()
        assertEquals(ExpenseCategory.MAINTENANCE, invalid.category)
        assertEquals(LocalDate.now(), invalid.expenseDate)
    }

    @Test
    fun testDashboardSummaryDtoToDomainMapsAllFieldsAndNegativeNoi() {
        val defaults = DashboardSummaryDto().toDomain()
        assertEquals(0, defaults.totalProperties)
        assertEquals(0, BigDecimal.ZERO.compareTo(defaults.netOperatingIncome))
        assertEquals("USD", defaults.currencyCode)

        val dto = DashboardSummaryDto(
            totalProperties = 4,
            totalUnits = 16,
            occupiedUnits = 12,
            vacantUnits = 3,
            maintenanceUnits = 1,
            occupancyRatePercentage = 75.5,
            totalCollectedRevenue = 15250.75,
            totalOverdueAmount = 950.25,
            totalExpenses = 16100.50,
            netOperatingIncome = -849.75,
            openMaintenanceRequestsCount = 2,
            currencyCode = "EUR"
        )
        val domain = dto.toDomain()

        assertEquals(4, domain.totalProperties)
        assertEquals(16, domain.totalUnits)
        assertEquals(12, domain.occupiedUnits)
        assertEquals(3, domain.vacantUnits)
        assertEquals(1, domain.maintenanceUnits)
        assertEquals(75.5, domain.occupancyRatePercentage, 0.0001)
        assertEquals(0, BigDecimal("15250.75").compareTo(domain.totalCollectedRevenue))
        assertEquals(0, BigDecimal("950.25").compareTo(domain.totalOverdueAmount))
        assertEquals(0, BigDecimal("16100.50").compareTo(domain.totalExpenses))
        assertEquals(0, BigDecimal("-849.75").compareTo(domain.netOperatingIncome))
        assertEquals(2, domain.openMaintenanceRequestsCount)
        assertEquals("EUR", domain.currencyCode)
    }

    @Test
    fun testOrganizationDtoToDomainHandlesOffsetZAndMalformedTimestamp() {
        val offsetDto = OrganizationDto(
            id = "org-1",
            name = "Offset Org",
            defaultCurrency = "USD",
            createdAt = "2026-03-14T10:30:00.123456+00:00"
        )
        val zDto = offsetDto.copy(createdAt = "2026-03-14T10:30:00.123456Z")
        assertEquals(zDto.toDomain().createdAt, offsetDto.toDomain().createdAt)

        val malformed = offsetDto.copy(createdAt = "not-a-timestamp").toDomain()
        assertNotNull(malformed.createdAt)
    }

    @Test
    fun testAuditLogDtoToDomainHandlesBlanksNullPayloadsTimestampsAndFallbacks() {
        val offsetDto = AuditLogDto(
            id = "aud-1",
            organizationId = "org-1",
            actorUserId = null,
            actorName = "",
            action = "UNKNOWN_ACTION",
            tableName = "leases",
            recordId = "l-1",
            oldValues = null,
            newValues = null,
            createdAt = "2026-03-14T10:30:00.123456+00:00"
        )
        val zDto = offsetDto.copy(createdAt = "2026-03-14T10:30:00.123456Z")
        val domain = offsetDto.toDomain()

        assertEquals("", domain.actorUserId)
        assertEquals("System", domain.actorName)
        assertEquals(AuditAction.UPDATE, domain.action)
        assertEquals("", domain.details)
        assertEquals(zDto.toDomain().createdAt, domain.createdAt)

        val withOldLeaseAndNonNumericAmount = offsetDto.copy(
            oldValues = kotlinx.serialization.json.buildJsonObject {
                put("lease_number", kotlinx.serialization.json.JsonPrimitive("L-2026-01"))
            },
            newValues = kotlinx.serialization.json.buildJsonObject {
                put("amount", kotlinx.serialization.json.JsonPrimitive("N/A"))
                put("currency_code", kotlinx.serialization.json.JsonPrimitive("USD"))
            }
        ).toDomain()
        assertEquals("#L-2026-01 • N/A USD", withOldLeaseAndNonNumericAmount.details)
    }

    @Test
    fun testUnitPaymentAndInstallmentFractionalBigDecimalAndEnumFallbacks() {
        val unit = UnitWithOccupancyDto(
            id = "u-1",
            organizationId = "org-1",
            propertyId = "p-1",
            propertyName = "Tower",
            unitNumber = "202",
            unitType = "BAD_TYPE",
            floorNumber = 2,
            bedrooms = 3,
            bathrooms = 2,
            areaSqm = 120.5,
            defaultRentAmount = 1250.75,
            operationalStatus = "BAD_OP",
            computedOccupancyStatus = "BAD_OCC"
        ).toDomain()
        assertEquals(0, BigDecimal("1250.75").compareTo(unit.defaultRentAmount))
        assertEquals(UnitType.RESIDENTIAL, unit.unitType)
        assertEquals(UnitOperationalStatus.AVAILABLE, unit.operationalStatus)
        assertEquals(UnitOccupancyStatus.VACANT, unit.computedOccupancyStatus)

        val paymentNoVoid = PaymentDto(
            id = "pay-1",
            organizationId = "org-1",
            leaseId = "l-1",
            tenantId = "t-1",
            amount = 499.95,
            paymentDate = "2026-04-01",
            paymentMethod = "CRYPTO",
            referenceNumber = "REC-2",
            idempotencyKey = "idem-2",
            voidReason = null
        ).toDomain()
        assertEquals(0, BigDecimal("499.95").compareTo(paymentNoVoid.amount))
        assertEquals(PaymentMethod.CASH, paymentNoVoid.paymentMethod)
        assertEquals(null, paymentNoVoid.voidReason)

        val paymentVoided = PaymentDto(
            id = "pay-2",
            organizationId = "org-1",
            leaseId = "l-1",
            tenantId = "t-1",
            amount = 499.95,
            paymentDate = "2026-04-01",
            paymentMethod = "BANK_TRANSFER",
            referenceNumber = "REC-3",
            idempotencyKey = "idem-3",
            status = "VOIDED",
            voidReason = "Duplicate"
        ).toDomain()
        assertEquals("Duplicate", paymentVoided.voidReason)
        assertEquals(PaymentMethod.BANK_TRANSFER, paymentVoided.paymentMethod)

        val inst = RentInstallmentDto(
            id = "i-1",
            organizationId = "org-1",
            leaseId = "l-1",
            installmentNumber = 2,
            dueDate = "2026-05-01",
            amountDue = 1000.50,
            amountPaid = 400.25,
            currencyCode = "USD",
            status = "BAD_STATUS"
        ).toDomain()
        assertEquals(0, BigDecimal("1000.50").compareTo(inst.amountDue))
        assertEquals(0, BigDecimal("400.25").compareTo(inst.amountPaid))
        assertEquals(InstallmentStatus.UNPAID, inst.status)
    }
}
