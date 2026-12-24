package com.proestate.app.core.util

import com.proestate.app.domain.model.UserRole

/**
 * صلاحيات الأدوار بناءً على سياسات RLS في قاعدة البيانات (supabase/migrations/003... وما بعدها)
 * هذه الدوال تستخدم فقط لإخفاء/تعطيل عناصر الواجهة - القاعدة تظل المرجع النهائي للتنفيذ
 */
object RolePermissions {

    // ── إدارة العقارات والوحدات ─────────────────────────────

    /** إنشاء عقار جديد */
    fun canCreateProperty(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** تعديل عقار موجود */
    fun canUpdateProperty(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** إنشاء وحدة جديدة */
    fun canCreateUnit(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** تعديل وحدة موجودة */
    fun canUpdateUnit(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** تغيير حالة تشغيل الوحدة (صيانة/متاح) */
    fun canToggleUnitStatus(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** عرض الملاك */
    fun canViewOwners(role: UserRole?): Boolean = role != null

    /** إنشاء/تعديل مالك */
    fun canManageOwners(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    // ── إدارة العقود والمستأجرين ───────────────────────────

    /** إنشاء عقد إيجار جديد */
    fun canCreateLease(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** إنهاء عقد إيجار */
    fun canTerminateLease(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    /** عرض المستأجرين */
    fun canViewTenants(role: UserRole?): Boolean = role != null

    /** إنشاء/تعديل مستأجر */
    fun canManageTenants(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER

    // ── الإدارة المالية ─────────────────────────────────────

    /** تسجيل سند قبض (دفع قسط) */
    fun canRecordPayment(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.ACCOUNTANT

    /** تسجيل مصروف */
    fun canRecordExpense(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.ACCOUNTANT

    /** إلغاء سند قبض */
    fun canVoidPayment(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.ACCOUNTANT

    /** عرض التقارير المالية */
    fun canViewFinancialReports(role: UserRole?): Boolean = role != null

    // ── الصيانة ────────────────────────────────────────────

    /** إنشاء طلب صيانة */
    fun canCreateMaintenanceRequest(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER || role == UserRole.MAINTENANCE_STAFF

    /** تحديث حالة طلب صيانة */
    fun canUpdateMaintenanceStatus(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.PROPERTY_MANAGER || role == UserRole.MAINTENANCE_STAFF

    /** عرض طلبات الصيانة */
    fun canViewMaintenance(role: UserRole?): Boolean = role != null

    // ── الإشعارات ───────────────────────────────────────────

    /** عرض الإشعارات */
    fun canViewNotifications(role: UserRole?): Boolean = role != null

    /** تحديد إشعار كمقروء */
    fun canMarkNotificationRead(role: UserRole?): Boolean = role != null

    // ── الإعدادات والتدقيق ──────────────────────────────────

    /** عرض سجل التدقيق */
    fun canViewAuditLogs(role: UserRole?): Boolean =
        role == UserRole.ORG_ADMIN || role == UserRole.READ_ONLY

    /** إدارة إعدادات المؤسسة */
    fun canManageOrgSettings(role: UserRole?): Boolean = role == UserRole.ORG_ADMIN

    // ── دوال مساعدة للرسائل ─────────────────────────────────

    /** إرجاع نص مترجم يوضح السبب عند عدم وجود صلاحية */
    fun getPermissionDeniedMessage(actionKey: Int, requiredRoles: List<UserRole>): String {
        // سيتم استخدامه مع stringResource في الـ Composable
        // المفتاح: err_permission_denied مع معامل نصي للأدوار المطلوبة
        val roleNames = requiredRoles.joinToString(", ") { it.name }
        return "Permission denied for action $actionKey. Required: $roleNames"
    }

    /** التحقق من صلاحية وإرجاع نتيجة مع رسالة توضيحية */
    fun checkPermission(
        role: UserRole?,
        check: (UserRole?) -> Boolean,
        actionDescription: String
    ): PermissionResult {
        val hasPermission = check(role)
        return if (hasPermission) {
            PermissionResult.Granted
        } else {
            PermissionResult.Denied(actionDescription)
        }
    }
}

sealed class PermissionResult {
    object Granted : PermissionResult()
    data class Denied(val actionDescription: String) : PermissionResult()
}