package com.proestate.app.core.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.proestate.app.R

/**
 * نص قابل للترجمة تنتجه الـ ViewModels وتحوّله الشاشات إلى نص حسب لغة التطبيق.
 */
sealed interface UiText {
    data class Res(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val value: String) : UiText

    @Composable
    fun asString(): String = when (this) {
        is Res -> stringResource(id, *args.toTypedArray())
        is Raw -> value
    }
}

fun uiRes(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())

/**
 * يحوّل رسائل أخطاء الخادم/قاعدة البيانات المعروفة إلى نص مترجم،
 * ويُبقي أي رسالة غير معروفة كنص خام (Raw) للعرض الآمن.
 * لا تُعرض أبداً استثناءات stack trace أو نصوص SQL أو معرفات داخلية.
 */
fun backendErrorToUiText(message: String?): UiText {
    val m = message.orEmpty().lowercase()

    return when {
        // أخطاء الصلاحيات والأمان
        m.contains("permission_denied") || m.contains("row-level security") || m.contains("rls") ||
                m.contains("unauthorized") || m.contains("forbidden") || m.contains("access denied") ->
            UiText.Res(R.string.err_permission)

        // أخطاء المصادقة
        m.contains("invalid login credentials") || m.contains("invalid_credentials") ||
                m.contains("sign-in failed") ->
            UiText.Res(R.string.err_invalid_credentials)

        m.contains("email not confirmed") ->
            UiText.Res(R.string.err_email_not_confirmed)

        m.contains("user already registered") || m.contains("already been registered") ||
                m.contains("email_exists") ->
            UiText.Res(R.string.err_user_already_exists)

        m.contains("password should be at least") || m.contains("weak_password") ->
            UiText.Res(R.string.err_weak_password)

        m.contains("rate limit") || m.contains("too many requests") ||
                m.contains("over_email_send_rate_limit") ->
            UiText.Res(R.string.err_rate_limit)

        m.contains("err_registration_failed") ->
            UiText.Res(R.string.err_registration_failed)

        m.contains("err_send_reset_email_failed") ->
            UiText.Res(R.string.err_send_reset_email_failed)

        m.contains("err_no_auth_user") || m.contains("unauthenticated") || m.contains("invalid_token") ||
                m.contains("token_expired") || m.contains("session_expired") ->
            UiText.Res(R.string.err_no_auth_user)

        m.contains("err_profile_not_found") || m.contains("profile_not_found") ->
            UiText.Res(R.string.err_profile_not_found)

        m.contains("err_fetch_profile_failed") || m.contains("fetch_profile_failed") ->
            UiText.Res(R.string.err_fetch_profile_failed)

        m.contains("err_update_profile_failed") || m.contains("update_profile_failed") ->
            UiText.Res(R.string.err_update_profile_failed)

        m.contains("err_signout_failed") || m.contains("signout_failed") ->
            UiText.Res(R.string.err_signout_failed)

        // أخطاء المنظمات
        m.contains("err_load_orgs_failed") || m.contains("load_orgs_failed") ->
            UiText.Res(R.string.err_load_orgs_failed)

        m.contains("err_create_org_failed") || m.contains("create_org_failed") ->
            UiText.Res(R.string.err_create_org_failed)

        m.contains("err_org_name") ->
            UiText.Res(R.string.err_org_name)

        // أخطاء العقارات والوحدات
        m.contains("err_load_properties_failed") || m.contains("load_properties_failed") ->
            UiText.Res(R.string.err_load_properties_failed)

        m.contains("err_create_property_failed") || m.contains("create_property_failed") ->
            UiText.Res(R.string.err_create_property_failed)

        m.contains("err_update_property_failed") || m.contains("update_property_failed") ->
            UiText.Res(R.string.err_update_property_failed)

        m.contains("err_load_units_failed") || m.contains("load_units_failed") || m.contains("err_load_units_property_failed") ->
            UiText.Res(R.string.err_load_units_failed)

        m.contains("err_create_unit_failed") || m.contains("create_unit_failed") ->
            UiText.Res(R.string.err_create_unit_failed)

        m.contains("err_update_unit_failed") || m.contains("update_unit_failed") ->
            UiText.Res(R.string.err_update_unit_failed)

        m.contains("err_update_unit_status_failed") || m.contains("update_unit_status_failed") ->
            UiText.Res(R.string.err_update_unit_status_failed)

        m.contains("err_duplicate_unit_number") || (m.contains("duplicate key") && m.contains("unit_number")) ->
            UiText.Res(R.string.err_duplicate_unit_number)

        m.contains("err_property_required") || m.contains("property_required") ->
            UiText.Res(R.string.err_property_required)

        m.contains("maintenance_blocked_occupied") || m.contains("unit_has_active_lease") ->
            UiText.Res(R.string.maintenance_blocked_occupied)

        m.contains("unit_under_maintenance") ->
            UiText.Res(R.string.err_unit_maintenance)

        // أخطاء الملاك
        m.contains("err_load_owners_failed") || m.contains("load_owners_failed") ->
            UiText.Res(R.string.err_load_owners_failed)

        m.contains("err_create_owner_failed") || m.contains("create_owner_failed") ->
            UiText.Res(R.string.err_create_owner_failed)

        m.contains("err_update_owner_failed") || m.contains("update_owner_failed") ->
            UiText.Res(R.string.err_update_owner_failed)

        // أخطاء العقود والمستأجرين
        m.contains("err_load_leases_failed") || m.contains("load_leases_failed") ->
            UiText.Res(R.string.err_load_leases_failed)

        m.contains("err_create_lease_failed") || m.contains("create_lease_failed") ->
            UiText.Res(R.string.err_create_lease_failed)

        m.contains("err_terminate_lease_failed") || m.contains("terminate_lease_failed") ||
                m.contains("lease_terminate_denied") ->
            UiText.Res(R.string.err_terminate_denied)

        m.contains("err_duplicate_lease_number") || (m.contains("duplicate key") && m.contains("lease_number")) ->
            UiText.Res(R.string.err_duplicate_lease_number)

        m.contains("err_lease_overlap") || m.contains("lease_overlap") ||
                m.contains("exclusion") || m.contains("23p01") ->
            UiText.Res(R.string.err_lease_overlap)

        m.contains("err_tenant_required") ->
            UiText.Res(R.string.err_tenant_required)

        m.contains("err_load_tenants_failed") || m.contains("load_tenants_failed") ->
            UiText.Res(R.string.err_load_tenants_failed)

        m.contains("err_create_tenant_failed") || m.contains("create_tenant_failed") ->
            UiText.Res(R.string.err_create_tenant_failed)

        m.contains("err_update_tenant_failed") || m.contains("update_tenant_failed") ->
            UiText.Res(R.string.err_update_tenant_failed)

        // أخطاء الأقساط
        m.contains("err_load_installments_failed") || m.contains("load_installments_failed") ||
                m.contains("err_load_installments_lease_failed") ->
            UiText.Res(R.string.err_load_installments_failed)

        m.contains("err_invalid_dates") || m.contains("err_end_after_start") ->
            UiText.Res(R.string.err_end_after_start)

        m.contains("err_overpayment") || m.contains("overpayment") ->
            UiText.Res(R.string.err_overpayment)

        m.contains("err_invalid_amount") ->
            UiText.Res(R.string.err_invalid_amount)

        // أخطاء المدفوعات
        m.contains("err_load_payments_failed") || m.contains("load_payments_failed") ->
            UiText.Res(R.string.err_load_payments_failed)

        m.contains("err_record_payment_failed") || m.contains("record_payment_failed") ->
            UiText.Res(R.string.err_record_payment_failed)

        m.contains("err_void_payment_failed") || m.contains("void_payment_failed") ->
            UiText.Res(R.string.err_void_payment_failed)

        m.contains("invalid_payment_date") ->
            UiText.Res(R.string.err_invalid_payment_date)

        m.contains("already_voided") ->
            UiText.Res(R.string.err_already_voided)

        m.contains("invalid_lease_status") ->
            UiText.Res(R.string.err_invalid_lease_status)

        m.contains("payment_not_found") || m.contains("owner_not_found") ->
            UiText.Res(R.string.err_not_found)

        // أخطاء المصروفات
        m.contains("err_load_expenses_failed") || m.contains("load_expenses_failed") ->
            UiText.Res(R.string.err_load_expenses_failed)

        m.contains("err_record_expense_failed") || m.contains("record_expense_failed") ->
            UiText.Res(R.string.err_record_expense_failed)

        // أخطاء الصيانة
        m.contains("err_load_maintenance_failed") || m.contains("load_maintenance_failed") ->
            UiText.Res(R.string.err_load_maintenance_failed)

        m.contains("err_create_maintenance_failed") || m.contains("create_maintenance_failed") ->
            UiText.Res(R.string.err_create_maintenance_failed)

        m.contains("err_update_maintenance_failed") || m.contains("update_maintenance_failed") ->
            UiText.Res(R.string.err_update_maintenance_failed)

        // أخطاء الإشعارات
        m.contains("err_load_notifications_failed") || m.contains("load_notifications_failed") ->
            UiText.Res(R.string.err_load_notifications_failed)

        m.contains("err_mark_notification_read_failed") || m.contains("mark_notification_read_failed") ->
            UiText.Res(R.string.err_mark_notification_read_failed)

        // أخطاء لوحة التحكم
        m.contains("err_load_dashboard_failed") || m.contains("load_dashboard_failed") ->
            UiText.Res(R.string.err_load_dashboard_failed)

        // أخطاء عامة
        m.contains("duplicate key") || m.contains("unique constraint") || m.contains("23505") ->
            UiText.Res(R.string.err_duplicate)

        m.contains("not_found") || m.contains("no rows") || m.contains("pgrst116") ->
            UiText.Res(R.string.err_not_found)

        m.contains("network") || m.contains("connection") || m.contains("timeout") ||
                m.contains("socket") || m.contains("io exception") ||
                m.contains("unknownhostexception") || m.contains("unable to resolve host") ||
                m.contains("connectexception") || m.contains("failed to connect") ->
            UiText.Res(R.string.err_network)

        m.isBlank() ->
            UiText.Res(R.string.err_generic)

        else -> {
            runCatching { Logger.e("Unmapped backend error: ${message.orEmpty()}") }
            UiText.Res(R.string.err_generic)
        }
    }
}