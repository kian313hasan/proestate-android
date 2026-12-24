package com.proestate.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.proestate.app.R
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.model.UserRole

@Composable
fun propertyTypeLabel(type: PropertyType): String = stringResource(
    when (type) {
        PropertyType.BUILDING -> R.string.prop_type_building
        PropertyType.VILLA -> R.string.prop_type_villa
        PropertyType.COMPOUND -> R.string.prop_type_compound
        PropertyType.COMMERCIAL_TOWER -> R.string.prop_type_commercial_tower
        PropertyType.WAREHOUSE -> R.string.prop_type_warehouse
    }
)

@Composable
fun unitTypeLabel(type: UnitType): String = stringResource(
    when (type) {
        UnitType.RESIDENTIAL -> R.string.unit_type_residential
        UnitType.COMMERCIAL -> R.string.unit_type_commercial
    }
)

@Composable
fun occupancyLabel(status: UnitOccupancyStatus): String = stringResource(
    when (status) {
        UnitOccupancyStatus.VACANT -> R.string.status_vacant
        UnitOccupancyStatus.OCCUPIED -> R.string.status_occupied
        UnitOccupancyStatus.RESERVED_FUTURE -> R.string.status_reserved
        UnitOccupancyStatus.UNDER_MAINTENANCE -> R.string.status_under_maintenance
    }
)

@Composable
fun leaseStatusLabel(status: LeaseStatus): String = stringResource(
    when (status) {
        LeaseStatus.ACTIVE -> R.string.lease_active
        LeaseStatus.TERMINATED -> R.string.lease_terminated
        LeaseStatus.EXPIRED -> R.string.lease_expired
        LeaseStatus.DRAFT -> R.string.lease_draft
        LeaseStatus.CANCELLED -> R.string.lease_cancelled
    }
)

@Composable
fun installmentStatusLabel(status: InstallmentStatus): String = stringResource(
    when (status) {
        InstallmentStatus.PAID -> R.string.status_paid
        InstallmentStatus.UNPAID -> R.string.status_unpaid
        InstallmentStatus.PARTIALLY_PAID -> R.string.status_partially_paid
        InstallmentStatus.OVERDUE -> R.string.status_overdue
        InstallmentStatus.CANCELLED -> R.string.status_cancelled
    }
)

@Composable
fun paymentMethodLabel(method: PaymentMethod): String = stringResource(
    when (method) {
        PaymentMethod.CASH -> R.string.method_cash
        PaymentMethod.BANK_TRANSFER -> R.string.method_bank
        PaymentMethod.CHECK -> R.string.method_cheque
    }
)

@Composable
fun expenseCategoryLabel(category: ExpenseCategory): String = stringResource(
    when (category) {
        ExpenseCategory.MAINTENANCE -> R.string.cat_maintenance
        ExpenseCategory.UTILITIES -> R.string.cat_utilities
        ExpenseCategory.TAXES -> R.string.cat_taxes
        ExpenseCategory.MANAGEMENT -> R.string.cat_management
        ExpenseCategory.OTHER -> R.string.cat_other
    }
)

@Composable
fun maintenanceStatusLabel(status: MaintenanceStatus): String = stringResource(
    when (status) {
        MaintenanceStatus.OPEN -> R.string.maintenance_status_open
        MaintenanceStatus.IN_PROGRESS -> R.string.maintenance_status_in_progress
        MaintenanceStatus.RESOLVED -> R.string.maintenance_status_resolved
        MaintenanceStatus.CLOSED -> R.string.maintenance_status_closed
    }
)

@Composable
fun maintenancePriorityLabel(priority: MaintenancePriority): String = stringResource(
    when (priority) {
        MaintenancePriority.LOW -> R.string.maintenance_priority_low
        MaintenancePriority.MEDIUM -> R.string.maintenance_priority_medium
        MaintenancePriority.HIGH -> R.string.maintenance_priority_high
        MaintenancePriority.URGENT -> R.string.maintenance_priority_urgent
    }
)

@Composable
fun frequencyLabel(freq: PaymentFrequency): String = stringResource(
    when (freq) {
        PaymentFrequency.MONTHLY -> R.string.freq_monthly
        PaymentFrequency.QUARTERLY -> R.string.freq_quarterly
        PaymentFrequency.YEARLY -> R.string.freq_yearly
    }
)

@Composable
fun roleLabel(role: UserRole): String = stringResource(
    when (role) {
        UserRole.ORG_ADMIN -> R.string.role_org_admin
        UserRole.PROPERTY_MANAGER -> R.string.role_property_manager
        UserRole.ACCOUNTANT -> R.string.role_accountant
        UserRole.MAINTENANCE_STAFF -> R.string.role_maintenance_staff
        UserRole.READ_ONLY -> R.string.role_read_only
    }
)

// Emoji helpers for priority and other enums
fun priorityEmoji(priority: MaintenancePriority): String = when (priority) {
    MaintenancePriority.LOW    -> "🟢"
    MaintenancePriority.MEDIUM -> "🟡"
    MaintenancePriority.HIGH   -> "🟠"
    MaintenancePriority.URGENT -> "🔴"
}