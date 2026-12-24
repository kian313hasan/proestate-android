package com.proestate.app.domain.model

enum class UserRole {
    ORG_ADMIN,
    PROPERTY_MANAGER,
    ACCOUNTANT,
    MAINTENANCE_STAFF,
    READ_ONLY
}

enum class PropertyType {
    BUILDING,
    VILLA,
    COMPOUND,
    COMMERCIAL_TOWER,
    WAREHOUSE
}

enum class UnitType {
    RESIDENTIAL,
    COMMERCIAL
}

enum class UnitOccupancyStatus {
    VACANT,
    OCCUPIED,
    RESERVED_FUTURE,
    UNDER_MAINTENANCE
}

enum class UnitOperationalStatus {
    AVAILABLE,
    UNDER_MAINTENANCE
}

enum class LeaseStatus {
    DRAFT,
    ACTIVE,
    EXPIRED,
    TERMINATED,
    CANCELLED
}

enum class PaymentFrequency {
    MONTHLY,
    QUARTERLY,
    YEARLY
}

enum class InstallmentStatus {
    UNPAID,
    PARTIALLY_PAID,
    PAID,
    OVERDUE,
    CANCELLED
}

enum class PaymentMethod {
    CASH,
    BANK_TRANSFER,
    CHECK
}

enum class PaymentStatus {
    POSTED,
    VOIDED
}

enum class MaintenancePriority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT
}

enum class MaintenanceStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}

enum class EntityType {
    LEASE,
    PAYMENT,
    MAINTENANCE,
    EXPENSE
}

enum class AuditAction {
    INSERT,
    UPDATE,
    VOID,
    STATUS_CHANGE
}