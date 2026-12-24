package com.proestate.app.core.util

import com.proestate.app.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive matrix test for all 22 boolean predicates in [RolePermissions] across
 * all 5 [UserRole] values plus `null` (132 combinations), mirroring Supabase RLS policies
 * in `supabase/migrations/003`, `013`, `014`, and `015`.
 */
class RolePermissionsTest {

    private val allRolesIncludingNull: List<UserRole?> = UserRole.entries + listOf(null)

    private data class PolicyCase(
        val name: String,
        val allowedRoles: Set<UserRole>,
        val predicate: (UserRole?) -> Boolean
    )

    private val allMemberRoles: Set<UserRole> = UserRole.entries.toSet()
    private val propertyAndLeaseWriters: Set<UserRole> = setOf(UserRole.ORG_ADMIN, UserRole.PROPERTY_MANAGER)
    private val financeWriters: Set<UserRole> = setOf(UserRole.ORG_ADMIN, UserRole.ACCOUNTANT)
    private val maintenanceWriters: Set<UserRole> = setOf(
        UserRole.ORG_ADMIN,
        UserRole.PROPERTY_MANAGER,
        UserRole.MAINTENANCE_STAFF
    )
    private val auditReaders: Set<UserRole> = setOf(UserRole.ORG_ADMIN, UserRole.READ_ONLY)
    private val adminOnly: Set<UserRole> = setOf(UserRole.ORG_ADMIN)

    private val policyMatrix: List<PolicyCase> = listOf(
        // Properties, units, owners (003 owners_write, properties_write, units_write)
        PolicyCase("canCreateProperty", propertyAndLeaseWriters, RolePermissions::canCreateProperty),
        PolicyCase("canUpdateProperty", propertyAndLeaseWriters, RolePermissions::canUpdateProperty),
        PolicyCase("canCreateUnit", propertyAndLeaseWriters, RolePermissions::canCreateUnit),
        PolicyCase("canUpdateUnit", propertyAndLeaseWriters, RolePermissions::canUpdateUnit),
        PolicyCase("canToggleUnitStatus", propertyAndLeaseWriters, RolePermissions::canToggleUnitStatus),
        PolicyCase("canViewOwners", allMemberRoles, RolePermissions::canViewOwners),
        PolicyCase("canManageOwners", propertyAndLeaseWriters, RolePermissions::canManageOwners),
        // Leases and tenants (003 tenants_write, leases_write; 013 terminate_lease; 015 create_and_activate_lease)
        PolicyCase("canCreateLease", propertyAndLeaseWriters, RolePermissions::canCreateLease),
        PolicyCase("canTerminateLease", propertyAndLeaseWriters, RolePermissions::canTerminateLease),
        PolicyCase("canViewTenants", allMemberRoles, RolePermissions::canViewTenants),
        PolicyCase("canManageTenants", propertyAndLeaseWriters, RolePermissions::canManageTenants),
        // Finance (003 expenses_write; 006/011 record_installment_payment, void_payment; 014 direct writes dropped)
        PolicyCase("canRecordPayment", financeWriters, RolePermissions::canRecordPayment),
        PolicyCase("canRecordExpense", financeWriters, RolePermissions::canRecordExpense),
        PolicyCase("canVoidPayment", financeWriters, RolePermissions::canVoidPayment),
        PolicyCase("canViewFinancialReports", allMemberRoles, RolePermissions::canViewFinancialReports),
        // Maintenance (003 maint_select, maint_write)
        PolicyCase("canCreateMaintenanceRequest", maintenanceWriters, RolePermissions::canCreateMaintenanceRequest),
        PolicyCase("canUpdateMaintenanceStatus", maintenanceWriters, RolePermissions::canUpdateMaintenanceStatus),
        PolicyCase("canViewMaintenance", allMemberRoles, RolePermissions::canViewMaintenance),
        // Notifications (003 notif_user)
        PolicyCase("canViewNotifications", allMemberRoles, RolePermissions::canViewNotifications),
        PolicyCase("canMarkNotificationRead", allMemberRoles, RolePermissions::canMarkNotificationRead),
        // Settings and audit logs (003 org_update, audit_select)
        PolicyCase("canViewAuditLogs", auditReaders, RolePermissions::canViewAuditLogs),
        PolicyCase("canManageOrgSettings", adminOnly, RolePermissions::canManageOrgSettings)
    )

    @Test
    fun allPredicates_matchDocumentedRlsMatrixAcrossAllRolesAndNull() {
        assertEquals(22, policyMatrix.size)
        assertEquals(6, allRolesIncludingNull.size)

        for (case in policyMatrix) {
            for (role in allRolesIncludingNull) {
                val expected = role != null && role in case.allowedRoles
                val actual = case.predicate(role)
                assertEquals(
                    "Mismatch for ${case.name}(role=$role)",
                    expected,
                    actual
                )
            }
        }
    }

    @Test
    fun checkPermission_returnsGrantedWhenAllowedAndDeniedOtherwise() {
        assertEquals(
            PermissionResult.Granted,
            RolePermissions.checkPermission(
                role = UserRole.ACCOUNTANT,
                check = RolePermissions::canRecordPayment,
                actionDescription = "Record payment"
            )
        )

        val denied = RolePermissions.checkPermission(
            role = UserRole.PROPERTY_MANAGER,
            check = RolePermissions::canRecordPayment,
            actionDescription = "Record payment"
        )
        assertTrue(denied is PermissionResult.Denied)
        assertEquals("Record payment", (denied as PermissionResult.Denied).actionDescription)

        val deniedNull = RolePermissions.checkPermission(
            role = null,
            check = RolePermissions::canViewAuditLogs,
            actionDescription = "View audit logs"
        )
        assertTrue(deniedNull is PermissionResult.Denied)
        assertEquals("View audit logs", (deniedNull as PermissionResult.Denied).actionDescription)
    }
}
