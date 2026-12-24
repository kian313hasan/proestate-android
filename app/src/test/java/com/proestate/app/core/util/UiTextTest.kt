package com.proestate.app.core.util

import com.proestate.app.R
import org.junit.Assert.assertEquals
import org.junit.Test

class UiTextTest {

    @Test
    fun `overpayment error maps to translated resource`() {
        assertEquals(
            UiText.Res(R.string.err_overpayment),
            backendErrorToUiText("OVERPAYMENT: Payment amount exceeds remaining balance")
        )
    }

    @Test
    fun `unit under maintenance error maps to translated resource`() {
        assertEquals(
            UiText.Res(R.string.err_unit_maintenance),
            backendErrorToUiText("UNIT_UNDER_MAINTENANCE: unit cannot be leased")
        )
    }

    @Test
    fun `unit with active lease maps to maintenance blocked message`() {
        assertEquals(
            UiText.Res(R.string.maintenance_blocked_occupied),
            backendErrorToUiText("UNIT_HAS_ACTIVE_LEASE: unit has a lease")
        )
    }

    @Test
    fun `terminate denied maps before generic permission error`() {
        assertEquals(
            UiText.Res(R.string.err_terminate_denied),
            backendErrorToUiText("LEASE_TERMINATE_DENIED")
        )
    }

    @Test
    fun `lease overlap by sql state and repo code maps to overlap message`() {
        assertEquals(
            UiText.Res(R.string.err_lease_overlap),
            backendErrorToUiText("conflicting key value violates exclusion constraint (23P01)")
        )
        assertEquals(
            UiText.Res(R.string.err_lease_overlap),
            backendErrorToUiText("LEASE_OVERLAP")
        )
    }

    @Test
    fun `auth and rpc error codes map to localized resources`() {
        assertEquals(UiText.Res(R.string.err_invalid_credentials), backendErrorToUiText("Invalid login credentials"))
        assertEquals(UiText.Res(R.string.err_email_not_confirmed), backendErrorToUiText("Email not confirmed"))
        assertEquals(UiText.Res(R.string.err_user_already_exists), backendErrorToUiText("User already registered"))
        assertEquals(UiText.Res(R.string.err_invalid_payment_date), backendErrorToUiText("INVALID_PAYMENT_DATE"))
        assertEquals(UiText.Res(R.string.err_already_voided), backendErrorToUiText("ALREADY_VOIDED"))
        assertEquals(UiText.Res(R.string.err_invalid_lease_status), backendErrorToUiText("INVALID_LEASE_STATUS"))
        assertEquals(UiText.Res(R.string.err_property_required), backendErrorToUiText("PROPERTY_REQUIRED"))
        assertEquals(UiText.Res(R.string.err_not_found), backendErrorToUiText("OWNER_NOT_FOUND"))
    }

    @Test
    fun `blank message maps to generic error`() {
        assertEquals(UiText.Res(R.string.err_generic), backendErrorToUiText(""))
        assertEquals(UiText.Res(R.string.err_generic), backendErrorToUiText(null))
    }

    @Test
    fun `unknown message falls back safely to generic error`() {
        assertEquals(UiText.Res(R.string.err_generic), backendErrorToUiText("something else"))
    }

    @Test
    fun `permission rls and auth rpc errors map to localized resources`() {
        val cases = listOf(
            "PERMISSION_DENIED: User does not have lease management role" to R.string.err_permission,
            "PERMISSION_DENIED: User does not have accountant role" to R.string.err_permission,
            "PERMISSION_DENIED: User does not have lease termination role" to R.string.err_permission,
            "PERMISSION_DENIED: User is not an active member of this organization" to R.string.err_permission,
            "new row violates row-level security policy" to R.string.err_permission,
            "forbidden" to R.string.err_permission,
            "access denied" to R.string.err_permission,
            "UNAUTHENTICATED: User must be logged in" to R.string.err_no_auth_user,
            "weak_password" to R.string.err_weak_password,
            "Password should be at least 8 characters" to R.string.err_weak_password,
            "over_email_send_rate_limit" to R.string.err_rate_limit,
            "Too many requests" to R.string.err_rate_limit,
            "session_expired" to R.string.err_no_auth_user,
            "invalid_token" to R.string.err_no_auth_user,
            "err_no_auth_user" to R.string.err_no_auth_user,
            "err_registration_failed" to R.string.err_registration_failed,
            "err_send_reset_email_failed" to R.string.err_send_reset_email_failed,
            "err_profile_not_found" to R.string.err_profile_not_found,
            "err_fetch_profile_failed" to R.string.err_fetch_profile_failed,
            "err_update_profile_failed" to R.string.err_update_profile_failed,
            "err_signout_failed" to R.string.err_signout_failed
        )
        for ((input, expectedRes) in cases) {
            assertEquals("Failed mapping for '$input'", UiText.Res(expectedRes), backendErrorToUiText(input))
        }
    }

    @Test
    fun `postgres constraints and domain rpc errors map to localized resources`() {
        val cases = listOf(
            "UNIT_NOT_FOUND: unit does not exist in this organization" to R.string.err_not_found,
            "INSTALLMENT_NOT_FOUND" to R.string.err_not_found,
            "LEASE_NOT_FOUND" to R.string.err_not_found,
            "PAYMENT_NOT_FOUND" to R.string.err_not_found,
            "duplicate key value violates unique constraint \"units_property_id_unit_number_key\"" to R.string.err_duplicate_unit_number,
            "duplicate key value violates unique constraint \"leases_organization_id_lease_number_key\"" to R.string.err_duplicate_lease_number,
            "ERROR: duplicate key value violates unique constraint (23505)" to R.string.err_duplicate,
            "PGRST116: JSON object requested, multiple (or no) rows returned" to R.string.err_not_found,
            "no rows returned" to R.string.err_not_found,
            "INVALID_PAYMENT_DATE: Payment date cannot be in the future" to R.string.err_invalid_payment_date,
            "INVALID_PAYMENT_DATE: Payment date cannot be before lease start date" to R.string.err_invalid_payment_date,
            "INVALID_PAYMENT_DATE: Payment date cannot be after lease effective end date" to R.string.err_invalid_payment_date,
            "INVALID_LEASE_STATUS: Only ACTIVE or DRAFT leases can be terminated" to R.string.err_invalid_lease_status
        )
        for ((input, expectedRes) in cases) {
            assertEquals("Failed mapping for '$input'", UiText.Res(expectedRes), backendErrorToUiText(input))
        }
    }

    @Test
    fun `repository fallback error codes map to localized resources`() {
        val cases = listOf(
            "err_load_orgs_failed" to R.string.err_load_orgs_failed,
            "err_create_org_failed" to R.string.err_create_org_failed,
            "err_org_name" to R.string.err_org_name,
            "err_load_properties_failed" to R.string.err_load_properties_failed,
            "err_create_property_failed" to R.string.err_create_property_failed,
            "err_update_property_failed" to R.string.err_update_property_failed,
            "err_load_units_failed" to R.string.err_load_units_failed,
            "err_load_units_property_failed" to R.string.err_load_units_failed,
            "err_create_unit_failed" to R.string.err_create_unit_failed,
            "err_update_unit_failed" to R.string.err_update_unit_failed,
            "err_update_unit_status_failed" to R.string.err_update_unit_status_failed,
            "err_load_owners_failed" to R.string.err_load_owners_failed,
            "err_create_owner_failed" to R.string.err_create_owner_failed,
            "err_update_owner_failed" to R.string.err_update_owner_failed,
            "err_load_leases_failed" to R.string.err_load_leases_failed,
            "err_create_lease_failed" to R.string.err_create_lease_failed,
            "err_terminate_lease_failed" to R.string.err_terminate_denied,
            "err_tenant_required" to R.string.err_tenant_required,
            "err_load_tenants_failed" to R.string.err_load_tenants_failed,
            "err_create_tenant_failed" to R.string.err_create_tenant_failed,
            "err_update_tenant_failed" to R.string.err_update_tenant_failed,
            "err_load_installments_failed" to R.string.err_load_installments_failed,
            "err_load_installments_lease_failed" to R.string.err_load_installments_failed,
            "err_invalid_dates" to R.string.err_end_after_start,
            "err_invalid_amount" to R.string.err_invalid_amount,
            "err_load_payments_failed" to R.string.err_load_payments_failed,
            "err_record_payment_failed" to R.string.err_record_payment_failed,
            "err_void_payment_failed" to R.string.err_void_payment_failed,
            "err_load_expenses_failed" to R.string.err_load_expenses_failed,
            "err_record_expense_failed" to R.string.err_record_expense_failed,
            "err_load_maintenance_failed" to R.string.err_load_maintenance_failed,
            "err_create_maintenance_failed" to R.string.err_create_maintenance_failed,
            "err_update_maintenance_failed" to R.string.err_update_maintenance_failed,
            "err_load_notifications_failed" to R.string.err_load_notifications_failed,
            "err_mark_notification_read_failed" to R.string.err_mark_notification_read_failed,
            "err_load_dashboard_failed" to R.string.err_load_dashboard_failed
        )
        for ((input, expectedRes) in cases) {
            assertEquals("Failed mapping for '$input'", UiText.Res(expectedRes), backendErrorToUiText(input))
        }
    }

    @Test
    fun `network error patterns map to err_network`() {
        val cases = listOf(
            "java.net.UnknownHostException: Unable to resolve host",
            "java.net.ConnectException: Failed to connect to host",
            "java.net.SocketTimeoutException: timeout",
            "network is unreachable",
            "IO exception during request"
        )
        for (input in cases) {
            assertEquals("Failed mapping for '$input'", UiText.Res(R.string.err_network), backendErrorToUiText(input))
        }
    }

    @Test
    fun `currently unmapped rpc and check errors fall back safely without exposing raw sql`() {
        val unmapped = listOf(
            "INVALID_DATES: End date must be greater than start date",
            "INVALID_AMOUNT: Payment must be greater than zero",
            "INVALID_NAME: Organization name is required",
            "INVALID_CURRENCY: Currency must be a 3-letter code",
            "IDEMPOTENCY_KEY_MISMATCH: Key already used with different parameters",
            "err_load_pending_installments_failed",
            "violates check constraint \"chk_expense_amount\""
        )
        for (input in unmapped) {
            assertEquals(
                "Expected safe generic fallback for currently unmapped error '$input'",
                UiText.Res(R.string.err_generic),
                backendErrorToUiText(input)
            )
        }
    }
}
