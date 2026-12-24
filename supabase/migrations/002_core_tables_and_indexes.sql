-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 002: Core Multi-Tenant Tables, Constraints, and Indexes
-- ==============================================================================

-- 1. جدول المؤسسات العقارية
CREATE TABLE IF NOT EXISTS public.organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    default_currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. جدول الملفات الشخصية للمستخدمين (مرتبط بنظام مصادقة Supabase Auth)
CREATE TABLE IF NOT EXISTS public.user_profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    phone TEXT NOT NULL DEFAULT '',
    preferred_locale VARCHAR(5) NOT NULL DEFAULT 'ar',
    fcm_token TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. جدول عضوية المؤسسات والأدوار (الربط بين المستخدم والمؤسسة)
CREATE TABLE IF NOT EXISTS public.organization_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    role org_role_enum NOT NULL DEFAULT 'READ_ONLY',
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (organization_id, user_id)
);

-- 4. جدول ملاك العقارات
CREATE TABLE IF NOT EXISTS public.owners (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    national_id TEXT NOT NULL DEFAULT '',
    phone TEXT NOT NULL DEFAULT '',
    email TEXT NOT NULL DEFAULT '',
    notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id)
);

-- 5. جدول العقارات والمباني
CREATE TABLE IF NOT EXISTS public.properties (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    owner_id UUID NOT NULL,
    name TEXT NOT NULL,
    property_type property_type_enum NOT NULL DEFAULT 'BUILDING',
    address TEXT NOT NULL DEFAULT '',
    city TEXT NOT NULL DEFAULT '',
    notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    FOREIGN KEY (owner_id, organization_id) REFERENCES public.owners(id, organization_id) ON DELETE RESTRICT
);

-- 6. جدول الوحدات العقارية
CREATE TABLE IF NOT EXISTS public.units (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    property_id UUID NOT NULL,
    unit_number TEXT NOT NULL,
    unit_type unit_type_enum NOT NULL DEFAULT 'RESIDENTIAL',
    floor_number INT NOT NULL DEFAULT 0,
    bedrooms INT NOT NULL DEFAULT 1,
    bathrooms INT NOT NULL DEFAULT 1,
    area_sqm NUMERIC(8,2) NOT NULL DEFAULT 0.00,
    default_rent_amount NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    operational_status unit_operational_status_enum NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    UNIQUE (property_id, unit_number),
    FOREIGN KEY (property_id, organization_id) REFERENCES public.properties(id, organization_id) ON DELETE RESTRICT,
    CONSTRAINT chk_unit_rent CHECK (default_rent_amount >= 0)
);

-- 7. جدول المستأجرين
CREATE TABLE IF NOT EXISTS public.tenants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    national_id TEXT NOT NULL DEFAULT '',
    phone TEXT NOT NULL DEFAULT '',
    email TEXT NOT NULL DEFAULT '',
    emergency_contact TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id)
);

-- 8. جدول عقود الإيجار
CREATE TABLE IF NOT EXISTS public.leases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    unit_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    lease_number TEXT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    effective_end_date DATE NOT NULL,
    total_contract_amount NUMERIC(12,2) NOT NULL,
    security_deposit NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'USD',
    payment_frequency payment_frequency_enum NOT NULL DEFAULT 'MONTHLY',
    status lease_status_enum NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    UNIQUE (organization_id, lease_number),
    FOREIGN KEY (unit_id, organization_id) REFERENCES public.units(id, organization_id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, organization_id) REFERENCES public.tenants(id, organization_id) ON DELETE RESTRICT,
    CONSTRAINT chk_lease_dates CHECK (end_date > start_date),
    CONSTRAINT chk_effective_end_date CHECK (effective_end_date >= start_date AND effective_end_date <= end_date),
    CONSTRAINT chk_lease_amount CHECK (total_contract_amount > 0)
);

-- 9. جدول أقساط الإيجار والاستحقاقات
CREATE TABLE IF NOT EXISTS public.rent_installments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    lease_id UUID NOT NULL,
    installment_number INT NOT NULL,
    due_date DATE NOT NULL,
    amount_due NUMERIC(12,2) NOT NULL,
    amount_paid NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'USD',
    status installment_status_enum NOT NULL DEFAULT 'UNPAID',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    UNIQUE (lease_id, installment_number),
    FOREIGN KEY (lease_id, organization_id) REFERENCES public.leases(id, organization_id) ON DELETE CASCADE,
    CONSTRAINT chk_amount_due CHECK (amount_due > 0),
    CONSTRAINT chk_amount_paid CHECK (amount_paid >= 0 AND amount_paid <= amount_due)
);

-- 10. جدول سندات القبض والدفعات المستلمة
CREATE TABLE IF NOT EXISTS public.payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    lease_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'USD',
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    payment_method payment_method_enum NOT NULL DEFAULT 'CASH',
    reference_number TEXT NOT NULL DEFAULT '',
    idempotency_key UUID NOT NULL UNIQUE,
    status payment_status_enum NOT NULL DEFAULT 'POSTED',
    void_reason TEXT,
    recorded_by UUID NOT NULL REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    FOREIGN KEY (lease_id, organization_id) REFERENCES public.leases(id, organization_id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, organization_id) REFERENCES public.tenants(id, organization_id) ON DELETE RESTRICT,
    CONSTRAINT chk_payment_amount CHECK (amount > 0)
);

-- 11. جدول تخصيص الدفعات على الأقساط
CREATE TABLE IF NOT EXISTS public.payment_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    payment_id UUID NOT NULL,
    installment_id UUID NOT NULL,
    allocated_amount NUMERIC(12,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    FOREIGN KEY (payment_id, organization_id) REFERENCES public.payments(id, organization_id) ON DELETE RESTRICT,
    FOREIGN KEY (installment_id, organization_id) REFERENCES public.rent_installments(id, organization_id) ON DELETE RESTRICT,
    CONSTRAINT chk_allocated_amount CHECK (allocated_amount > 0)
);

-- 12. جدول المصروفات التشغيلية
CREATE TABLE IF NOT EXISTS public.expenses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    property_id UUID NOT NULL,
    unit_id UUID,
    maintenance_request_id UUID,
    category TEXT NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'USD',
    expense_date DATE NOT NULL DEFAULT CURRENT_DATE,
    description TEXT NOT NULL DEFAULT '',
    recorded_by UUID NOT NULL REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    FOREIGN KEY (property_id, organization_id) REFERENCES public.properties(id, organization_id) ON DELETE RESTRICT,
    FOREIGN KEY (unit_id, organization_id) REFERENCES public.units(id, organization_id) ON DELETE SET NULL,
    CONSTRAINT chk_expense_amount CHECK (amount > 0)
);

-- 13. جدول طلبات الصيانة
CREATE TABLE IF NOT EXISTS public.maintenance_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    unit_id UUID NOT NULL,
    tenant_id UUID,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    priority maintenance_priority_enum NOT NULL DEFAULT 'MEDIUM',
    status maintenance_status_enum NOT NULL DEFAULT 'OPEN',
    assigned_to UUID REFERENCES auth.users(id),
    estimated_cost NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    actual_cost NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    FOREIGN KEY (unit_id, organization_id) REFERENCES public.units(id, organization_id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, organization_id) REFERENCES public.tenants(id, organization_id) ON DELETE SET NULL,
    CONSTRAINT chk_maint_costs CHECK (estimated_cost >= 0 AND actual_cost >= 0)
);

-- 14. جدول بيانات المرفقات والوثائق
CREATE TABLE IF NOT EXISTS public.attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    entity_type entity_type_enum NOT NULL,
    entity_id UUID NOT NULL,
    file_path TEXT NOT NULL,
    file_name TEXT NOT NULL,
    mime_type TEXT NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id),
    CONSTRAINT chk_file_size CHECK (file_size_bytes > 0 AND file_size_bytes <= 5242880) -- 5MB limit
);

-- 15. جدول التنبيهات والإشعارات
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    notification_type TEXT NOT NULL,
    reference_id UUID,
    dedup_key TEXT NOT NULL UNIQUE,
    is_read BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id)
);

-- 16. جدول سجل التدقيق غير القابل للتعديل
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    actor_user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    actor_name TEXT NOT NULL DEFAULT 'System',
    action audit_action_enum NOT NULL,
    table_name TEXT NOT NULL,
    record_id UUID NOT NULL,
    old_values JSONB,
    new_values JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, organization_id)
);

-- ==============================================================================
-- إنشاء الفهارس لتسريع الاستعلامات وعزل المؤسسات (B-Tree Performance Indexes)
-- ==============================================================================
CREATE INDEX IF NOT EXISTS idx_memberships_user ON public.organization_memberships(user_id, organization_id);
CREATE INDEX IF NOT EXISTS idx_owners_org ON public.owners(organization_id);
CREATE INDEX IF NOT EXISTS idx_properties_org ON public.properties(organization_id);
CREATE INDEX IF NOT EXISTS idx_units_org ON public.units(organization_id, property_id);
CREATE INDEX IF NOT EXISTS idx_tenants_org ON public.tenants(organization_id);
CREATE INDEX IF NOT EXISTS idx_leases_org_status ON public.leases(organization_id, unit_id, status);
CREATE INDEX IF NOT EXISTS idx_installments_org_due ON public.rent_installments(organization_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_payments_org_date ON public.payments(organization_id, payment_date);
CREATE INDEX IF NOT EXISTS idx_payment_alloc_payment ON public.payment_allocations(payment_id);
CREATE INDEX IF NOT EXISTS idx_expenses_org_date ON public.expenses(organization_id, expense_date);
CREATE INDEX IF NOT EXISTS idx_maintenance_org_status ON public.maintenance_requests(organization_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_attachments_entity ON public.attachments(organization_id, entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON public.notifications(user_id, is_read);
CREATE INDEX IF NOT EXISTS idx_audit_logs_record ON public.audit_logs(organization_id, table_name, record_id);