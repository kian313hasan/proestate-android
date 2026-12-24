-- ==============================================================================
-- ProEstate — Migration 011: Add optional p_payment_date to record_installment_payment
-- Problem: RPC uses CURRENT_DATE, but user should be able to enter payment date.
-- Solution: Add optional p_payment_date parameter with server-side validation:
--   - Not in far future (max +1 day for timezone)
--   - Not before lease start_date
--   - Not after lease effective_end_date (or end_date if not terminated)
-- Backward compatible: if NULL, defaults to CURRENT_DATE.
-- ==============================================================================

CREATE OR REPLACE FUNCTION public.record_installment_payment(
    p_org_id UUID,
    p_installment_id UUID,
    p_amount NUMERIC(12,2),
    p_payment_method payment_method_enum,
    p_reference_number TEXT,
    p_idempotency_key UUID,
    p_payment_date DATE DEFAULT NULL  -- NEW: optional user-entered date
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_existing_payment RECORD;
    v_installment RECORD;
    v_lease RECORD;
    v_payment_id UUID;
    v_new_paid NUMERIC(12,2);
    v_new_status installment_status_enum;
    v_payment_date DATE;
BEGIN
    -- التحقق الأمني
    IF NOT public.has_org_role(p_org_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED: User does not have accountant role';
    END IF;

    -- التحقق من مفتاح عدم التكرار (Idempotency Check)
    SELECT * INTO v_existing_payment
    FROM public.payments
    WHERE idempotency_key = p_idempotency_key;

    IF FOUND THEN
        IF v_existing_payment.organization_id = p_org_id AND v_existing_payment.amount = p_amount THEN
            RETURN jsonb_build_object(
                'success', true,
                'message', 'PAYMENT_ALREADY_RECORDED',
                'payment_id', v_existing_payment.id,
                'amount', v_existing_payment.amount
            );
        ELSE
            RAISE EXCEPTION 'IDEMPOTENCY_KEY_MISMATCH: Key already used with different parameters';
        END IF;
    END IF;

    -- قفل صف القسط لمنع العمليات المتزامنة
    SELECT * INTO v_installment
    FROM public.rent_installments
    WHERE id = p_installment_id AND organization_id = p_org_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'INSTALLMENT_NOT_FOUND';
    END IF;

    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Payment must be greater than zero';
    END IF;

    IF p_amount > (v_installment.amount_due - v_installment.amount_paid) THEN
        RAISE EXCEPTION 'OVERPAYMENT: Payment amount exceeds remaining balance';
    END IF;

    -- Fetch lease for date validation
    SELECT * INTO v_lease
    FROM public.leases
    WHERE id = v_installment.lease_id AND organization_id = p_org_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'LEASE_NOT_FOUND';
    END IF;

    -- Determine payment date with validation
    v_payment_date := COALESCE(p_payment_date, CURRENT_DATE);

    -- Validate: not in far future (allow +1 day for timezone differences)
    IF v_payment_date > (CURRENT_DATE + INTERVAL '1 day') THEN
        RAISE EXCEPTION 'INVALID_PAYMENT_DATE: Payment date cannot be in the future';
    END IF;

    -- Validate: not before lease start_date
    IF v_payment_date < v_lease.start_date THEN
        RAISE EXCEPTION 'INVALID_PAYMENT_DATE: Payment date cannot be before lease start date';
    END IF;

    -- Validate: not after lease effective_end_date
    IF v_payment_date > v_lease.effective_end_date THEN
        RAISE EXCEPTION 'INVALID_PAYMENT_DATE: Payment date cannot be after lease effective end date';
    END IF;

    v_payment_id := gen_random_uuid();

    -- إدراج سند القبض في جدول payments
    INSERT INTO public.payments (
        id,
        organization_id,
        lease_id,
        tenant_id,
        amount,
        currency_code,
        payment_date,
        payment_method,
        reference_number,
        idempotency_key,
        status,
        recorded_by,
        created_at
    )
    SELECT
        v_payment_id,
        p_org_id,
        v_installment.lease_id,
        l.tenant_id,
        p_amount,
        v_installment.currency_code,
        v_payment_date,  -- Use validated date
        p_payment_method,
        COALESCE(p_reference_number, ''),
        p_idempotency_key,
        'POSTED',
        auth.uid(),
        now()
    FROM public.leases l
    WHERE l.id = v_installment.lease_id;

    -- ربط الدفعة بالقسط في payment_allocations
    INSERT INTO public.payment_allocations (
        id,
        organization_id,
        payment_id,
        installment_id,
        allocated_amount,
        created_at
    ) VALUES (
        gen_random_uuid(),
        p_org_id,
        v_payment_id,
        p_installment_id,
        p_amount,
        now()
    );

    -- تحديث القسط ورصيده المتبقي
    v_new_paid := v_installment.amount_paid + p_amount;
    IF v_new_paid >= v_installment.amount_due THEN
        v_new_status := 'PAID';
    ELSE
        v_new_status := 'PARTIALLY_PAID';
    END IF;

    UPDATE public.rent_installments
    SET amount_paid = v_new_paid,
        status = v_new_status
    WHERE id = p_installment_id;

    RETURN jsonb_build_object(
        'success', true,
        'payment_id', v_payment_id,
        'installment_id', p_installment_id,
        'allocated_amount', p_amount,
        'installment_status', v_new_status,
        'remaining_balance', (v_installment.amount_due - v_new_paid),
        'payment_date', v_payment_date
    );
END;
$$;

-- Grant execute to authenticated users only
REVOKE ALL ON FUNCTION public.record_installment_payment(UUID, UUID, NUMERIC, payment_method_enum, TEXT, UUID, DATE) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.record_installment_payment(UUID, UUID, NUMERIC, payment_method_enum, TEXT, UUID, DATE) TO authenticated;

-- Rollback note:
-- DROP FUNCTION IF EXISTS public.record_installment_payment(UUID, UUID, NUMERIC, payment_method_enum, TEXT, UUID, DATE);
-- Old 6-parameter version will need to be recreated if rollback needed.