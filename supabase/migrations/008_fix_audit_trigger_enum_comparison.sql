-- ==============================================================================
-- ProEstate — Migration 008: Fix process_audit_log enum comparison
-- المشكلة: مقارنة OLD.status بالنص 'POSTED' كانت تُقيَّم على كل الجداول، فتفشل
-- على leases (lease_status_enum) وغيرها. الحل: شرط متداخل + مقارنة كنص.
-- لا يغيّر أي جدول أو Trigger أو سياسة، ويعيد تعريف الدالة فقط.
-- ==============================================================================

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

        -- المقارنة كنص ومتداخلة: لا تُقيَّم قيم enum الخاصة بـ payments على جداول أخرى
        IF (TG_TABLE_NAME = 'payments') THEN
            IF (OLD.status::text = 'POSTED' AND NEW.status::text = 'VOIDED') THEN
                v_action := 'VOID';
            ELSIF (OLD.status::text IS DISTINCT FROM NEW.status::text) THEN
                v_action := 'STATUS_CHANGE';
            END IF;
        ELSE
            IF (OLD.status::text IS DISTINCT FROM NEW.status::text) THEN
                v_action := 'STATUS_CHANGE';
            END IF;
        END IF;
    ELSIF (TG_OP = 'DELETE') THEN
        v_action := 'UPDATE';
        v_org_id := OLD.organization_id;
        v_record_id := OLD.id;
        v_old := to_jsonb(OLD);
    END IF;

    INSERT INTO public.audit_logs (
        id, organization_id, actor_user_id, actor_name, action,
        table_name, record_id, old_values, new_values, created_at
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