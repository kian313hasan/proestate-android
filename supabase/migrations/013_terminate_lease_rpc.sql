-- ==============================================================================
-- ProEstate — Migration 013: Atomic terminate_lease RPC
-- Problem: App terminateLease does direct writes; overlap constraint uses
-- daterange(start_date, effective_end_date) for TERMINATED leases too, so a
-- terminated lease keeps blocking the unit until its original end_date, and
-- forcing unit AVAILABLE can wrongly clear a real maintenance status.
-- Solution: Atomic SECURITY DEFINER RPC with role check (ORG_ADMIN, PROPERTY_MANAGER)
-- that sets TERMINATED, sets effective_end_date to today clamped between
-- start_date and end_date (respect CHECK constraints), cancels future UNPAID
-- installments with nothing paid, and leaves unit operational_status alone.
-- ==============================================================================

CREATE OR REPLACE FUNCTION public.terminate_lease(
    p_org_id UUID,
    p_lease_id UUID
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_lease RECORD;
    v_today DATE := CURRENT_DATE;
    v_effective_end DATE;
    v_cancelled_count INT := 0;
BEGIN
    -- التحقق الأمني من الصلاحيات
    IF NOT public.has_org_role(p_org_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED: User does not have lease termination role';
    END IF;

    -- قفل صف العقد وتحميله
    SELECT * INTO v_lease
    FROM public.leases
    WHERE id = p_lease_id AND organization_id = p_org_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'LEASE_NOT_FOUND';
    END IF;

    IF v_lease.status = 'TERMINATED' THEN
        RETURN jsonb_build_object(
            'success', true,
            'message', 'ALREADY_TERMINATED',
            'lease_id', p_lease_id,
            'cancelled_installments', 0
        );
    END IF;

    IF v_lease.status NOT IN ('ACTIVE', 'DRAFT') THEN
        RAISE EXCEPTION 'INVALID_LEASE_STATUS: Only ACTIVE or DRAFT leases can be terminated';
    END IF;

    -- تحديد تاريخ الإنهاء الفعلي: اليوم مضبوط بين start_date و end_date
    v_effective_end := GREATEST(v_lease.start_date, LEAST(v_today, v_lease.end_date));

    -- تحديث العقد إلى TERMINATED مع effective_end_date المحسوب
    UPDATE public.leases
    SET status = 'TERMINATED',
        effective_end_date = v_effective_end
    WHERE id = p_lease_id AND organization_id = p_org_id;

    -- إلغاء الأقساط المستقبلية غير المدفوعة (UNPAID و due_date > effective_end_date)
    -- فقط تلك التي amount_paid = 0
    UPDATE public.rent_installments
    SET status = 'CANCELLED'
    WHERE lease_id = p_lease_id
      AND organization_id = p_org_id
      AND status = 'UNPAID'
      AND amount_paid = 0
      AND due_date > v_effective_end;

    GET DIAGNOSTICS v_cancelled_count = ROW_COUNT;

    RETURN jsonb_build_object(
        'success', true,
        'lease_id', p_lease_id,
        'effective_end_date', v_effective_end,
        'cancelled_installments', v_cancelled_count
    );
END;
$$;

-- منح صلاحيات التنفيذ للمستخدمين المصادقين فقط
REVOKE ALL ON FUNCTION public.terminate_lease(UUID, UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.terminate_lease(UUID, UUID) TO authenticated;

-- Rollback note:
-- DROP FUNCTION IF EXISTS public.terminate_lease(UUID, UUID);
-- App will fall back to direct writes (current behavior).