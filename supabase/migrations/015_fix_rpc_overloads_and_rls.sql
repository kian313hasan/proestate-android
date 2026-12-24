-- ==============================================================================
-- ProEstate — Migration 015: Resolve RPC Overload Conflicts, Fix Lease Installment
-- Calculation, Add user_profiles INSERT RLS Policy, and Harden Notifications RPC
-- ==============================================================================
-- Changes:
--   1. Consolidate create_and_activate_lease into a single canonical function
--      using payment_frequency_enum and calendar-based installment counting.
--   2. Drop the legacy 6-parameter record_installment_payment overload from
--      migration 006 so the 7-parameter signature from migration 011 is unique.
--   3. Add a self-insert RLS policy on public.user_profiles for authenticated users.
--   4. Require is_org_member(p_org_id) inside generate_due_notifications(p_org_id).
-- No existing table rows are deleted or modified by this migration.
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. Drop both overloaded signatures of create_and_activate_lease and recreate
--    a single canonical function with accurate calendar installment counting.
-- ------------------------------------------------------------------------------
DROP FUNCTION IF EXISTS public.create_and_activate_lease(
    UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, TEXT
);

DROP FUNCTION IF EXISTS public.create_and_activate_lease(
    UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, public.payment_frequency_enum
);

CREATE OR REPLACE FUNCTION public.create_and_activate_lease(
    p_org_id UUID,
    p_unit_id UUID,
    p_tenant_id UUID,
    p_lease_number TEXT,
    p_start_date DATE,
    p_end_date DATE,
    p_total_amount NUMERIC(12,2),
    p_deposit NUMERIC(12,2),
    p_currency VARCHAR(3),
    p_frequency public.payment_frequency_enum
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_lease_id UUID := gen_random_uuid();
    v_age INTERVAL;
    v_total_months NUMERIC;
    v_installments_count INT;
    v_interval_step INTERVAL;
    v_installment_amount NUMERIC(12,2);
    v_remainder NUMERIC(12,2);
    v_current_due_date DATE;
    v_i INT;
    v_amount NUMERIC(12,2);
BEGIN
    IF NOT public.has_org_role(p_org_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::public.org_role_enum[]) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED: User does not have lease management role';
    END IF;

    IF p_end_date <= p_start_date THEN
        RAISE EXCEPTION 'INVALID_DATES: End date must be greater than start date';
    END IF;

    IF p_total_amount <= 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Total contract amount must be greater than zero';
    END IF;

    IF COALESCE(p_deposit, 0) < 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Security deposit cannot be negative';
    END IF;

    -- Compute calendar duration in months accurately (fixes EXTRACT(EPOCH FROM int) bug)
    v_age := AGE(p_end_date::TIMESTAMP, p_start_date::TIMESTAMP);
    v_total_months := (EXTRACT(YEAR FROM v_age) * 12)
                    + EXTRACT(MONTH FROM v_age)
                    + (EXTRACT(DAY FROM v_age) / 30.0);

    IF p_frequency = 'MONTHLY' THEN
        v_installments_count := GREATEST(1, ROUND(v_total_months)::INT);
        v_interval_step := INTERVAL '1 month';
    ELSIF p_frequency = 'QUARTERLY' THEN
        v_installments_count := GREATEST(1, ROUND(v_total_months / 3.0)::INT);
        v_interval_step := INTERVAL '3 months';
    ELSE -- YEARLY
        v_installments_count := GREATEST(1, ROUND(v_total_months / 12.0)::INT);
        v_interval_step := INTERVAL '1 year';
    END IF;

    v_installment_amount := TRUNC(p_total_amount / v_installments_count, 2);
    v_remainder := p_total_amount - (v_installment_amount * v_installments_count);

    -- Insert ACTIVE lease (triggers unit maintenance guard, GIST overlap check, and audit log)
    INSERT INTO public.leases (
        id,
        organization_id,
        unit_id,
        tenant_id,
        lease_number,
        start_date,
        end_date,
        effective_end_date,
        total_contract_amount,
        security_deposit,
        currency_code,
        payment_frequency,
        status,
        created_at
    ) VALUES (
        v_lease_id,
        p_org_id,
        p_unit_id,
        p_tenant_id,
        trim(p_lease_number),
        p_start_date,
        p_end_date,
        p_end_date,
        p_total_amount,
        COALESCE(p_deposit, 0.00),
        upper(trim(p_currency)),
        p_frequency,
        'ACTIVE',
        now()
    );

    -- Anchor each due date from p_start_date to prevent end-of-month drift
    FOR v_i IN 1..v_installments_count LOOP
        v_current_due_date := (p_start_date + ((v_i - 1) * v_interval_step))::DATE;

        IF v_i = v_installments_count THEN
            v_amount := v_installment_amount + v_remainder;
        ELSE
            v_amount := v_installment_amount;
        END IF;

        INSERT INTO public.rent_installments (
            id,
            organization_id,
            lease_id,
            installment_number,
            due_date,
            amount_due,
            amount_paid,
            currency_code,
            status,
            created_at
        ) VALUES (
            gen_random_uuid(),
            p_org_id,
            v_lease_id,
            v_i,
            v_current_due_date,
            v_amount,
            0.00,
            upper(trim(p_currency)),
            'UNPAID',
            now()
        );
    END LOOP;

    RETURN jsonb_build_object(
        'success', true,
        'lease_id', v_lease_id,
        'installments_created', v_installments_count,
        'total_amount', p_total_amount
    );
END;
$$;

REVOKE ALL ON FUNCTION public.create_and_activate_lease(
    UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, public.payment_frequency_enum
) FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.create_and_activate_lease(
    UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, public.payment_frequency_enum
) TO authenticated;

-- ------------------------------------------------------------------------------
-- 2. Drop stale 6-parameter record_installment_payment overload (migration 006)
--    so the 7-parameter version with p_payment_date DEFAULT NULL (migration 011)
--    is the sole unambiguous candidate.
-- ------------------------------------------------------------------------------
DROP FUNCTION IF EXISTS public.record_installment_payment(
    UUID, UUID, NUMERIC, public.payment_method_enum, TEXT, UUID
);

-- ------------------------------------------------------------------------------
-- 3. Add missing INSERT RLS policy on public.user_profiles so authenticated users
--    can insert/upsert ONLY their own profile row (id = auth.uid()).
-- ------------------------------------------------------------------------------
DROP POLICY IF EXISTS user_profiles_insert ON public.user_profiles;

CREATE POLICY user_profiles_insert ON public.user_profiles
    FOR INSERT TO authenticated
    WITH CHECK (id = auth.uid());

-- ------------------------------------------------------------------------------
-- 4. Harden public.generate_due_notifications(p_org_id) with org membership check
-- ------------------------------------------------------------------------------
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
    IF NOT public.is_org_member(p_org_id) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED: User is not an active member of this organization';
    END IF;

    -- A. Installments due within 3 days or overdue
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

    -- B. Active leases expiring within 30 days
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
