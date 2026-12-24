package com.proestate.app.data.remote.mapper

import com.proestate.app.core.util.DateFormatter
import com.proestate.app.data.remote.dto.AuditLogDto
import com.proestate.app.data.remote.dto.ExpenseDto
import com.proestate.app.data.remote.dto.MaintenanceRequestDto
import com.proestate.app.data.remote.dto.PaymentDto
import com.proestate.app.domain.model.AuditAction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BackendDtoAndTimestampMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseInstant_handlesPostgresOffsetAndUtcZ() {
        val fromOffset = DateFormatter.parseInstant("2026-10-18T14:30:00.123456+00:00")
        val fromPlus330 = DateFormatter.parseInstant("2026-10-18T18:00:00+03:30")
        val fromUtcZ = DateFormatter.parseInstant("2026-10-18T14:30:00.123456Z")

        assertEquals(fromUtcZ, fromOffset)
        assertEquals(Instant.parse("2026-10-18T14:30:00Z"), fromPlus330)
    }

    @Test
    fun paymentDtoToDomain_preservesLeaseNumberAndVoidReason() {
        val dto = PaymentDto(
            id = "pay-9",
            organizationId = "org-1",
            leaseId = "lease-1",
            tenantId = "tenant-1",
            amount = 750.0,
            paymentDate = "2026-11-01",
            paymentMethod = "BANK_TRANSFER",
            referenceNumber = "REC-900",
            idempotencyKey = "00000000-0000-0000-0000-000000000009",
            status = "VOIDED",
            voidReason = "Duplicate transfer"
        )

        val domain = dto.toDomain(leaseNumber = "L-2026-09")

        assertEquals("L-2026-09", domain.leaseNumber)
        assertEquals("Duplicate transfer", domain.voidReason)
        assertEquals("VOIDED", domain.status)
    }

    @Test
    fun auditLogDtoToDomain_handlesNullableActorAndJsonPayloads() {
        val dto = AuditLogDto(
            id = "aud-1",
            organizationId = "org-1",
            actorUserId = null,
            actorName = "System",
            action = "VOID",
            tableName = "payments",
            recordId = "pay-9",
            oldValues = buildJsonObject { put("status", "POSTED") },
            newValues = buildJsonObject {
                put("reference_number", "REC-900")
                put("status", "VOIDED")
                put("amount", "750.00")
                put("currency_code", "USD")
                put("void_reason", "Duplicate transfer")
            },
            createdAt = "2026-11-01T10:15:00+00:00"
        )

        val item = dto.toDomain()

        assertEquals("", item.actorUserId)
        assertEquals(AuditAction.VOID, item.action)
        assertTrue(item.details.contains("#REC-900"))
        assertTrue(item.details.contains("POSTED → VOIDED"))
        assertTrue(item.details.contains("Duplicate transfer"))
    }

    @Test
    fun maintenanceAndExpenseDtos_decodeLiveDatabaseJsonShape() {
        val maintJson = """
            {"id":"m-1","organization_id":"org-1","unit_id":"u-1","tenant_id":null,
             "title":"Fix Pipe","description":"Kitchen","priority":"HIGH","status":"OPEN",
             "assigned_to":null,"estimated_cost":50.0,"actual_cost":0.0,
             "created_at":"2026-11-05T09:00:00+00:00"}
        """.trimIndent()
        val maintDto = json.decodeFromString<MaintenanceRequestDto>(maintJson)
        assertEquals("m-1", maintDto.id)
        assertNull(maintDto.tenantId)

        val expJson = """
            {"id":"e-1","organization_id":"org-1","property_id":"p-1","unit_id":null,
             "maintenance_request_id":null,"category":"UTILITIES","amount":120.5,
             "currency_code":"USD","expense_date":"2026-11-06","description":"Water"}
        """.trimIndent()
        val expDto = json.decodeFromString<ExpenseDto>(expJson)
        assertEquals("p-1", expDto.propertyId)
        assertEquals("USD", expDto.currencyCode)
    }
}
