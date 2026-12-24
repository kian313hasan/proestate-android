-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 003: Security Helper Functions & Comprehensive RLS Policies
-- ==============================================================================

-- 1. دالة التحقق من عضوية المستخدم النشطة في المؤسسة
CREATE OR REPLACE FUNCTION public.is_org_member(target_org_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.organization_memberships
        WHERE organization_id = target_org_id
          AND user_id = auth.uid()
          AND is_active = true
    );
$$;

-- 2. دالة التحقق من امتلاك المستخدم لدور محدد أو أكثر داخل المؤسسة
CREATE OR REPLACE FUNCTION public.has_org_role(target_org_id UUID, allowed_roles org_role_enum[])
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.organization_memberships
        WHERE organization_id = target_org_id
          AND user_id = auth.uid()
          AND role = ANY(allowed_roles)
          AND is_active = true
    );
$$;

-- سحب صلاحيات التنفيذ من العموم وحصرها للمستخدمين المسجلين فقط
REVOKE ALL ON FUNCTION public.is_org_member(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.is_org_member(UUID) TO authenticated;

REVOKE ALL ON FUNCTION public.has_org_role(UUID, org_role_enum[]) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.has_org_role(UUID, org_role_enum[]) TO authenticated;

-- ==============================================================================
-- تفعيل Row Level Security (RLS) على كافة الجداول الـ 16
-- ==============================================================================
ALTER TABLE public.organizations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.organization_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.owners ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.properties ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.units ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.tenants ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.leases ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rent_installments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_allocations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.expenses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.maintenance_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attachments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

-- ==============================================================================
-- سياسات الأمان للجداول الفردية
-- ==============================================================================

-- user_profiles: المستخدم يدير ملفه الشخصي فقط
CREATE POLICY user_profiles_select ON public.user_profiles
    FOR SELECT TO authenticated
    USING (id = auth.uid() OR EXISTS (
        SELECT 1 FROM public.organization_memberships m1
        JOIN public.organization_memberships m2 ON m1.organization_id = m2.organization_id
        WHERE m1.user_id = auth.uid() AND m2.user_id = public.user_profiles.id AND m1.is_active = true
    ));

CREATE POLICY user_profiles_update ON public.user_profiles
    FOR UPDATE TO authenticated
    USING (id = auth.uid())
    WITH CHECK (id = auth.uid());

-- organizations: أعضاء المؤسسة يمكنهم القراءة، وإنشاء المؤسسة متاح لأي مستخدم مسجل
CREATE POLICY org_select ON public.organizations
    FOR SELECT TO authenticated
    USING (public.is_org_member(id));

CREATE POLICY org_insert ON public.organizations
    FOR INSERT TO authenticated
    WITH CHECK (true);

CREATE POLICY org_update ON public.organizations
    FOR UPDATE TO authenticated
    USING (public.has_org_role(id, ARRAY['ORG_ADMIN']::org_role_enum[]))
    WITH CHECK (public.has_org_role(id, ARRAY['ORG_ADMIN']::org_role_enum[]));

-- organization_memberships: المدير يدير العضويات والأعضاء يقرؤون زملاءهم
CREATE POLICY memberships_select ON public.organization_memberships
    FOR SELECT TO authenticated
    USING (public.is_org_member(organization_id) OR user_id = auth.uid());

CREATE POLICY memberships_admin_manage ON public.organization_memberships
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN']::org_role_enum[]));

-- owners, properties, units: قراءة لجميع الأعضاء، تعديل للمدير ومدير العقارات
CREATE POLICY owners_select ON public.owners
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY owners_write ON public.owners
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]));

CREATE POLICY properties_select ON public.properties
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY properties_write ON public.properties
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]));

CREATE POLICY units_select ON public.units
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY units_write ON public.units
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]));

-- tenants, leases: إدارة من قبل المدير ومدير العقارات
CREATE POLICY tenants_select ON public.tenants
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY tenants_write ON public.tenants
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]));

CREATE POLICY leases_select ON public.leases
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY leases_write ON public.leases
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]));

-- rent_installments, payments, payment_allocations, expenses: قراءة للأعضاء، وكتابة للمحاسب والمدير
CREATE POLICY installments_select ON public.rent_installments
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY installments_write ON public.rent_installments
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]));

CREATE POLICY payments_select ON public.payments
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY payments_insert ON public.payments
    FOR INSERT TO authenticated
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]));
CREATE POLICY payments_update ON public.payments
    FOR UPDATE TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]));

CREATE POLICY payment_allocations_select ON public.payment_allocations
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY payment_allocations_insert ON public.payment_allocations
    FOR INSERT TO authenticated
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]));

CREATE POLICY expenses_select ON public.expenses
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY expenses_write ON public.expenses
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]));

-- maintenance_requests: قراءة للأعضاء، تحديث لفني الصيانة والمدير
CREATE POLICY maint_select ON public.maintenance_requests
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY maint_write ON public.maintenance_requests
    FOR ALL TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER', 'MAINTENANCE_STAFF']::org_role_enum[]))
    WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER', 'MAINTENANCE_STAFF']::org_role_enum[]));

-- attachments: للمؤسسة فقط
CREATE POLICY attachments_select ON public.attachments
    FOR SELECT TO authenticated USING (public.is_org_member(organization_id));
CREATE POLICY attachments_insert ON public.attachments
    FOR INSERT TO authenticated WITH CHECK (public.is_org_member(organization_id));

-- notifications: كل مستخدم يرى إشعاراته فقط
CREATE POLICY notif_user ON public.notifications
    FOR ALL TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- audit_logs: قراءة للمدير والمراقب فقط، ومنع التعديل والحذف نهائياً لجميع المستخدمين
CREATE POLICY audit_select ON public.audit_logs
    FOR SELECT TO authenticated
    USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN', 'READ_ONLY']::org_role_enum[]));
CREATE POLICY audit_no_delete ON public.audit_logs FOR DELETE TO authenticated USING (false);
CREATE POLICY audit_no_update ON public.audit_logs FOR UPDATE TO authenticated USING (false);

-- ==============================================================================
-- إعداد وتأمين Supabase Storage للوثائق والمرفقات
-- ==============================================================================
INSERT INTO storage.buckets (id, name, public)
VALUES ('organization-files', 'organization-files', false)
ON CONFLICT (id) DO NOTHING;

CREATE POLICY storage_org_isolation_select ON storage.objects
    FOR SELECT TO authenticated
    USING (
        bucket_id = 'organization-files'
        AND public.is_org_member((storage.foldername(name))[1]::UUID)
    );

CREATE POLICY storage_org_isolation_insert ON storage.objects
    FOR INSERT TO authenticated
    WITH CHECK (
        bucket_id = 'organization-files'
        AND public.is_org_member((storage.foldername(name))[1]::UUID)
    );