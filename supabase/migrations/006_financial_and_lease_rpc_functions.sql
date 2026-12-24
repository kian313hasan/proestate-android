-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 006: Atomic Financial & Lease RPC Functions (Zero-Race Condition)
-- ==============================================================================

-- 1. دالة إنشاء وتفعيل العقد وتوليد أقساطه ذرياً (Create & Activate Lease)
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
    p_frequency payment_frequency_enum
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_lease_id UUID := gen_random_uuid();
    v_installments_count INT;
    v_interval_step INTERVAL;
    v_installment_amount NUMERIC(12,2);
    v_remainder NUMERIC(12,2);
    v_current_due_date DATE;
    v_i INT;
    v_amount NUMERIC(12,2);
BEGIN
    -- التحقق الأمني من صلاحيات المستخدم
    IF NOT public.has_org_role(p_org_id, ARRAY['ORG_ADMIN', 'PROPERTY_MANAGER']::org_role_enum[]) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED: User does not have lease management role';
    END IF;

    -- التحقق من منطقية التواريخ والمبالغ
    IF p_end_date <= p_start_date THEN
        RAISE EXCEPTION 'INVALID_DATES: End date must be greater than start date';
    END IF;
    IF p_total_amount <= 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Total contract amount must be greater than zero';
    END IF;

    -- حساب عدد الأقساط والفاصل الزمني بناءً على دورية السداد
    IF p_frequency = 'MONTHLY' THEN
        v_installments_count := GREATEST(1, ROUND(EXTRACT(EPOCH FROM (p_end_date - p_start_date)) / (86400 * 30)));
        v_interval_step := INTERVAL '1 month';
    ELSIF p_frequency = 'QUARTERLY' THEN
        v_installments_count := GREATEST(1, ROUND(EXTRACT(EPOCH FROM (p_end_date - p_start_date)) / (86400 * 90)));
        v_interval_step := INTERVAL '3 months';
    ELSE -- YEARLY
        v_installments_count := GREATEST(1, ROUND(EXTRACT(EPOCH FROM (p_end_date - p_start_date)) / (86400 * 365)));
        v_interval_step := INTERVAL '1 year';
    END IF;

    -- تقسيم المبلغ وتحديد المتبقي من كسور التقريب
    v_installment_amount := TRUNC(p_total_amount / v_installments_count, 2);
    v_remainder := p_total_amount - (v_installment_amount * v_installments_count);

    -- إدراج العقد كعقد نشط مباشرة (سيفحص قيد GIST تداخل التواريخ تلقائياً هنا!)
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
        p_lease_number,
        p_start_date,
        p_end_date,
        p_end_date,
        p_total_amount,
        p_deposit,
        p_currency,
        p_frequency,
        'ACTIVE',
        now()
    );

    -- توليد الأقساط وحفظها في المعاملة نفسها
    v_current_due_date := p_start_date;
    FOR v_i IN 1..v_installments_count LOOP
        IF v_i = v_installments_count THEN
            v_amount := v_installment_amount + v_remainder; -- إضافة الهللات المتبقية للقسط الأخير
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
            p_currency,
            'UNPAID',
            now()
        );

        v_current_due_date := (v_current_due_date + v_interval_step)::DATE;
    END LOOP;

    RETURN jsonb_build_object(
        'success', true,
        'lease_id', v_lease_id,
        'installments_created', v_installments_count,
        'total_amount', p_total_amount
    );
END;
$$;

-- 2. دالة تسجيل الدفعة المالية (معالجة عدم التكرار ودعم الدفعات الجزئية)
CREATE OR REPLACE FUNCTION public.record_installment_payment(
    p_org_id UUID,
    p_installment_id UUID,
    p_amount NUMERIC(12,2),
    p_payment_method payment_method_enum,
    p_reference_number TEXT,
    p_idempotency_key UUID
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_existing_payment RECORD;
    v_installment RECORD;
    v_payment_id UUID;
    v_new_paid NUMERIC(12,2);
    v_new_status installment_status_enum;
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
        CURRENT_DATE,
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
        'remaining_balance', (v_installment.amount_due - v_new_paid)
    );
END;
$$;

-- 3. دالة إلغاء الدفعة وإعادة الرصيد (Void Payment)
CREATE OR REPLACE FUNCTION public.void_payment(
    p_org_id UUID,
    p_payment_id UUID,
    p_void_reason TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_payment RECORD;
    r_alloc RECORD;
    v_new_paid NUMERIC(12,2);
    v_new_status installment_status_enum;
BEGIN
    IF NOT public.has_org_role(p_org_id, ARRAY['ORG_ADMIN', 'ACCOUNTANT']::org_role_enum[]) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED';
    END IF;

    SELECT * INTO v_payment
    FROM public.payments
    WHERE id = p_payment_id AND organization_id = p_org_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'PAYMENT_NOT_FOUND';
    END IF;

    IF v_payment.status = 'VOIDED' THEN
        RAISE EXCEPTION 'ALREADY_VOIDED';
    END IF;

    -- إعادة طرح المبالغ من الأقساط المرتبطة
    FOR r_alloc IN
        SELECT *
        FROM public.payment_allocations
        WHERE payment_id = p_payment_id AND organization_id = p_org_id
    LOOP
        UPDATE public.rent_installments
        SET amount_paid = GREATEST(0.00, amount_paid - r_alloc.allocated_amount),
            status = CASE
                WHEN (amount_paid - r_alloc.allocated_amount) <= 0 THEN 'UNPAID'::installment_status_enum
                ELSE 'PARTIALLY_PAID'::installment_status_enum
            END
        WHERE id = r_alloc.installment_id;
    END LOOP;

    -- تحديث حالة الدفعة إلى VOIDED مع ذكر السبب
    UPDATE public.payments
    SET status = 'VOIDED',
        void_reason = COALESCE(p_void_reason, 'Voided by user request')
    WHERE id = p_payment_id;

    RETURN jsonb_build_object(
        'success', true,
        'payment_id', p_payment_id,
        'status', 'VOIDED'
    );
END;
$$;

-- 4. استعلام لوحة التحكم الحقيقية (Dashboard Summary)
CREATE OR REPLACE FUNCTION public.get_dashboard_summary(p_org_id UUID)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_currency VARCHAR(3) := 'USD';
    v_total_props INT := 0;
    v_total_units INT := 0;
    v_occupied_units INT := 0;
    v_vacant_units INT := 0;
    v_occupancy_rate NUMERIC(5,2) := 0.00;
    v_total_collected NUMERIC(12,2) := 0.00;
    v_total_overdue NUMERIC(12,2) := 0.00;
    v_total_expenses NUMERIC(12,2) := 0.00;
    v_net_income NUMERIC(12,2) := 0.00;
    v_open_maint INT := 0;
BEGIN
    IF NOT public.is_org_member(p_org_id) THEN
        RAISE EXCEPTION 'PERMISSION_DENIED';
    END IF;

    SELECT default_currency INTO v_currency FROM public.organizations WHERE id = p_org_id;
    SELECT COUNT(*) INTO v_total_props FROM public.properties WHERE organization_id = p_org_id;
    SELECT COUNT(*) INTO v_total_units FROM public.units WHERE organization_id = p_org_id;

    SELECT COUNT(*) INTO v_occupied_units
    FROM public.units_with_occupancy
    WHERE organization_id = p_org_id AND computed_occupancy_status = 'OCCUPIED';

    v_vacant_units := GREATEST(0, v_total_units - v_occupied_units);

    IF v_total_units > 0 THEN
        v_occupancy_rate := ROUND((v_occupied_units::NUMERIC / v_total_units::NUMERIC) * 100, 2);
    END IF;

    SELECT COALESCE(SUM(amount), 0.00) INTO v_total_collected
    FROM public.payments
    WHERE organization_id = p_org_id AND status = 'POSTED';

    SELECT COALESCE(SUM(amount_due - amount_paid), 0.00) INTO v_total_overdue
    FROM public.rent_installments
    WHERE organization_id = p_org_id
      AND status IN ('UNPAID', 'PARTIALLY_PAID')
      AND due_date < CURRENT_DATE;

    SELECT COALESCE(SUM(amount), 0.00) INTO v_total_expenses
    FROM public.expenses
    WHERE organization_id = p_org_id;

    v_net_income := v_total_collected - v_total_expenses;

    SELECT COUNT(*) INTO v_open_maint
    FROM public.maintenance_requests
    WHERE organization_id = p_org_id AND status IN ('OPEN', 'IN_PROGRESS');

    RETURN jsonb_build_object(
        'totalProperties', v_total_props,
        'totalUnits', v_total_units,
        'occupiedUnits', v_occupied_units,
        'vacantUnits', v_vacant_units,
        'occupancyRatePercentage', v_occupancy_rate,
        'totalCollectedRevenue', v_total_collected,
        'totalOverdueAmount', v_total_overdue,
        'totalExpenses', v_total_expenses,
        'netOperatingIncome', v_net_income,
        'openMaintenanceRequestsCount', v_open_maint,
        'currencyCode', COALESCE(v_currency, 'USD')
    );
END;
$$;

-- منح صلاحيات التنفيذ للمستخدمين المصادقين فقط
REVOKE ALL ON FUNCTION public.create_and_activate_lease(UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, payment_frequency_enum) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.create_and_activate_lease(UUID, UUID, UUID, TEXT, DATE, DATE, NUMERIC, NUMERIC, VARCHAR, payment_frequency_enum) TO authenticated;

REVOKE ALL ON FUNCTION public.record_installment_payment(UUID, UUID, NUMERIC, payment_method_enum, TEXT, UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.record_installment_payment(UUID, UUID, NUMERIC, payment_method_enum, TEXT, UUID) TO authenticated;

REVOKE ALL ON FUNCTION public.void_payment(UUID, UUID, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.void_payment(UUID, UUID, TEXT) TO authenticated;

REVOKE ALL ON FUNCTION public.get_dashboard_summary(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.get_dashboard_summary(UUID) TO authenticated;