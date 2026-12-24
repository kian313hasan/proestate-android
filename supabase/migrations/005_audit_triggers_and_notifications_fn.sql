-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 005: Audit Triggers & Smart Notifications Generator
-- ==============================================================================

-- 1. دالة تريجر التدقيق التلقائي للعمليات الحساسة
CREATE OR REPLACE FUNCTION public.process_audit_log()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_actor_id UUID;
    v_actor_name TEXT := 'System';
    v_action audit_action_enum;
    v_org_id UUID;
    v_record_id UUID;
    v_old JSONB := NULL;
    v_new JSONB := NULL;
BEGIN
    v_actor_id := auth.uid();

    IF v_actor_id IS NOT NULL THEN
        SELECT full_name INTO v_actor_name
        FROM public.user_profiles
        WHERE id = v_actor_id;

        IF v_actor_name IS NULL OR v_actor_name = '' THEN
            v_actor_name := 'Authorized User';
        END IF;
    END IF;

    IF (TG_OP = 'INSERT') THEN
        v_action := 'INSERT';
        v_org_id := NEW.organization_id;
        v_record_id := NEW.id;
        v_new := to_jsonb(NEW);
    ELSIF (TG_OP = 'UPDATE') THEN
        v_action := 'UPDATE';
        v_org_id := NEW.organization_id;
        v_record_id := NEW.id;
        v_old := to_jsonb(OLD);
        v_new := to_jsonb(NEW);

        -- تمييز حالة الإلغاء كإجراء خاص
        IF (TG_TABLE_NAME = 'payments' AND OLD.status = 'POSTED' AND NEW.status = 'VOIDED') THEN
            v_action := 'VOID';
        ELSIF (OLD.status IS DISTINCT FROM NEW.status) THEN
            v_action := 'STATUS_CHANGE';
        END IF;
    ELSIF (TG_OP = 'DELETE') THEN
        v_action := 'UPDATE';
        v_org_id := OLD.organization_id;
        v_record_id := OLD.id;
        v_old := to_jsonb(OLD);
    END IF;

    INSERT INTO public.audit_logs (
        id,
        organization_id,
        actor_user_id,
        actor_name,
        action,
        table_name,
        record_id,
        old_values,
        new_values,
        created_at
    ) VALUES (
        gen_random_uuid(),
        v_org_id,
        v_actor_id,
        COALESCE(v_actor_name, 'System'),
        v_action,
        TG_TABLE_NAME,
        v_record_id,
        v_old,
        v_new,
        now()
    );

    RETURN COALESCE(NEW, OLD);
END;
$$;

-- ربط التريجر بالجداول المالية والتعاقدية الأساسية
DROP TRIGGER IF EXISTS trg_audit_leases ON public.leases;
CREATE TRIGGER trg_audit_leases
AFTER INSERT OR UPDATE ON public.leases
FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();

DROP TRIGGER IF EXISTS trg_audit_payments ON public.payments;
CREATE TRIGGER trg_audit_payments
AFTER INSERT OR UPDATE ON public.payments
FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();

DROP TRIGGER IF EXISTS trg_audit_expenses ON public.expenses;
CREATE TRIGGER trg_audit_expenses
AFTER INSERT OR UPDATE ON public.expenses
FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();

DROP TRIGGER IF EXISTS trg_audit_maintenance ON public.maintenance_requests;
CREATE TRIGGER trg_audit_maintenance
AFTER INSERT OR UPDATE ON public.maintenance_requests
FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();

-- ==============================================================================
-- 2. دالة توليد التنبيهات الذكية (استحقاق أقساط، متأخرات، انتهاء عقود)
-- ==============================================================================
CREATE OR REPLACE FUNCTION public.generate_due_notifications(p_org_id UUID)
RETURNS INT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_count INT := 0;
    r RECORD;
    v_admin RECORD;
BEGIN
    -- أ. تنبيه الأقساط المستحقة خلال 3 أيام أو المتأخرة اليوم
    FOR r IN
        SELECT
            i.id AS installment_id,
            i.organization_id,
            i.installment_number,
            i.due_date,
            i.amount_due,
            i.amount_paid,
            i.currency_code,
            l.lease_number,
            t.full_name AS tenant_name,
            u.unit_number
        FROM public.rent_installments i
        JOIN public.leases l ON l.id = i.lease_id AND l.organization_id = i.organization_id
        JOIN public.tenants t ON t.id = l.tenant_id AND t.organization_id = i.organization_id
        JOIN public.units u ON u.id = l.unit_id AND u.organization_id = i.organization_id
        WHERE i.organization_id = p_org_id
          AND i.status IN ('UNPAID', 'PARTIALLY_PAID')
          AND i.due_date <= (CURRENT_DATE + INTERVAL '3 days')
    LOOP
        -- إرسال الإشعار لجميع مدراء ومحاسبي المؤسسة
        FOR v_admin IN
            SELECT user_id
            FROM public.organization_memberships
            WHERE organization_id = p_org_id
              AND role IN ('ORG_ADMIN', 'ACCOUNTANT', 'PROPERTY_MANAGER')
              AND is_active = true
        LOOP
            INSERT INTO public.notifications (
                id,
                organization_id,
                user_id,
                title,
                body,
                notification_type,
                reference_id,
                dedup_key,
                is_read,
                created_at
            ) VALUES (
                gen_random_uuid(),
                p_org_id,
                v_admin.user_id,
                'استحقاق قسط إيجار',
                'القسط رقم ' || r.installment_number || ' للوحدة ' || r.unit_number || ' (' || r.tenant_name || ') يستحق في ' || r.due_date,
                'INSTALLMENT_DUE',
                r.installment_id,
                'NOTIF_INST_' || r.installment_id || '_' || r.due_date || '_' || v_admin.user_id,
                false,
                now()
            )
            ON CONFLICT (dedup_key) DO NOTHING;

            IF FOUND THEN
                v_count := v_count + 1;
            END IF;
        END LOOP;
    END LOOP;

    -- ب. تنبيه العقود التي تنتهي خلال 30 يوماً
    FOR r IN
        SELECT
            l.id AS lease_id,
            l.lease_number,
            l.effective_end_date,
            u.unit_number,
            t.full_name AS tenant_name
        FROM public.leases l
        JOIN public.units u ON u.id = l.unit_id AND u.organization_id = l.organization_id
        JOIN public.tenants t ON t.id = l.tenant_id AND t.organization_id = l.organization_id
        WHERE l.organization_id = p_org_id
          AND l.status = 'ACTIVE'
          AND l.effective_end_date <= (CURRENT_DATE + INTERVAL '30 days')
          AND l.effective_end_date >= CURRENT_DATE
    LOOP
        FOR v_admin IN
            SELECT user_id
            FROM public.organization_memberships
            WHERE organization_id = p_org_id
              AND role IN ('ORG_ADMIN', 'PROPERTY_MANAGER')
              AND is_active = true
        LOOP
            INSERT INTO public.notifications (
                id,
                organization_id,
                user_id,
                title,
                body,
                notification_type,
                reference_id,
                dedup_key,
                is_read,
                created_at
            ) VALUES (
                gen_random_uuid(),
                p_org_id,
                v_admin.user_id,
                'قرب انتهاء عقد إيجار',
                'ينتهي العقد رقم ' || r.lease_number || ' للوحدة ' || r.unit_number || ' في ' || r.effective_end_date,
                'LEASE_EXPIRING',
                r.lease_id,
                'NOTIF_LEASE_EXP_' || r.lease_id || '_' || r.effective_end_date || '_' || v_admin.user_id,
                false,
                now()
            )
            ON CONFLICT (dedup_key) DO NOTHING;

            IF FOUND THEN
                v_count := v_count + 1;
            END IF;
        END LOOP;
    END LOOP;

    RETURN v_count;
END;
$$;

REVOKE ALL ON FUNCTION public.generate_due_notifications(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.generate_due_notifications(UUID) TO authenticated;