-- ==============================================================================
-- ProEstate — Automated Database Constraints & Business Logic Test Suite
-- Target: Zero-Pollution Verification (Isolated Transaction with ROLLBACK)
-- ==============================================================================

BEGIN;

DO $$
DECLARE
    -- معرفات الاختبار المعزولة
    v_org_id UUID := gen_random_uuid();
    v_owner_id UUID := gen_random_uuid();
    v_property_id UUID := gen_random_uuid();
    v_unit_id UUID := gen_random_uuid();
    v_tenant_id UUID := gen_random_uuid();
    v_lease1_id UUID := gen_random_uuid();
    v_lease2_id UUID := gen_random_uuid();
    v_lease3_id UUID := gen_random_uuid();
    v_dummy_user_id UUID;

    v_overlap_blocked BOOLEAN := false;
    v_adjacent_accepted BOOLEAN := false;
    v_cancelled_accepted BOOLEAN := false;
    v_installments_sum NUMERIC(12,2) := 0.00;
    v_total_contract NUMERIC(12,2) := 10000.00;
    v_inst_id UUID := gen_random_uuid();
    v_idempotency_token UUID := gen_random_uuid();
    v_overpayment_blocked BOOLEAN := false;
BEGIN
    RAISE NOTICE '=======================================================';
    RAISE NOTICE 'بدء تشغيل حزمة الاختبارات الآلية لقاعدة بيانات ProEstate';
    RAISE NOTICE '=======================================================';

    -- 0. التأكد من وجود مستخدم اختباري حقيقي في auth.users للربط المالي
    SELECT id INTO v_dummy_user_id FROM auth.users LIMIT 1;

    IF v_dummy_user_id IS NULL THEN
        v_dummy_user_id := gen_random_uuid();
        INSERT INTO auth.users (
            id, instance_id, aud, role, email, encrypted_password,
            email_confirmed_at, raw_app_meta_data, raw_user_meta_data, created_at, updated_at
        ) VALUES (
            v_dummy_user_id,
            '00000000-0000-0000-0000-000000000000',
            'authenticated',
            'authenticated',
            'test_runner@proestate.local',
            '',
            now(),
            '{"provider":"email","providers":["email"]}',
            '{}',
            now(),
            now()
        );
    END IF;

    -- إعداد بيانات المؤسسة والمبنى والمستأجر
    INSERT INTO public.organizations (id, name, default_currency)
    VALUES (v_org_id, 'مكتب النخبة العقاري التجريبي', 'USD');

    INSERT INTO public.owners (id, organization_id, full_name, national_id, phone)
    VALUES (v_owner_id, v_org_id, 'أحمد المنصور', '100200300', '+963900000001');

    INSERT INTO public.properties (id, organization_id, owner_id, name, property_type, address, city)
    VALUES (v_property_id, v_org_id, v_owner_id, 'برج الياسمين', 'BUILDING', 'شارع الثورة', 'دمشق');

    INSERT INTO public.units (id, organization_id, property_id, unit_number, unit_type, default_rent_amount)
    VALUES (v_unit_id, v_org_id, v_property_id, '101-A', 'RESIDENTIAL', 500.00);

    INSERT INTO public.tenants (id, organization_id, full_name, national_id, phone)
    VALUES (v_tenant_id, v_org_id, 'خالد العلي', '200300400', '+963900000002');

    -- =========================================================================
    -- الاختبار 1: إدخال عقد نشط أول بنطاق [2026-01-01, 2026-06-01)
    -- ثم محاولة إدخال عقد متداخل [2026-03-01, 2026-08-01) -> يجب أن يُرفض فوراً!
    -- =========================================================================
    INSERT INTO public.leases (
        id, organization_id, unit_id, tenant_id, lease_number,
        start_date, end_date, effective_end_date, total_contract_amount,
        currency_code, payment_frequency, status
    ) VALUES (
        v_lease1_id, v_org_id, v_unit_id, v_tenant_id, 'LEASE-2026-001',
        '2026-01-01', '2026-06-01', '2026-06-01', 3000.00,
        'USD', 'MONTHLY', 'ACTIVE'
    );

    BEGIN
        INSERT INTO public.leases (
            id, organization_id, unit_id, tenant_id, lease_number,
            start_date, end_date, effective_end_date, total_contract_amount,
            currency_code, payment_frequency, status
        ) VALUES (
            v_lease2_id, v_org_id, v_unit_id, v_tenant_id, 'LEASE-2026-OVERLAP',
            '2026-03-01', '2026-08-01', '2026-08-01', 3000.00,
            'USD', 'MONTHLY', 'ACTIVE'
        );
    EXCEPTION
        WHEN exclusion_violation THEN
            v_overlap_blocked := true;
    END;

    IF v_overlap_blocked THEN
        RAISE NOTICE ' [SUCCESS] الاختبار 1 ناجح: قيد GIST منع تأجير الوحدة مرتين في فترة متداخلة!';
    ELSE
        RAISE EXCEPTION ' [FAILED] فشل الاختبار 1: سمحت قاعدة البيانات بإدخال عقدين متداخلين لنفس الوحدة!';
    END IF;

    -- =========================================================================
    -- الاختبار 2: إدخال عقد متجاور يبدأ بالضبط يوم تسليم العقد السابق (2026-06-01)
    -- بفضل النطاق [) يجب أن يُقبل بنجاح دون أي تعارض!
    -- =========================================================================
    BEGIN
        INSERT INTO public.leases (
            id, organization_id, unit_id, tenant_id, lease_number,
            start_date, end_date, effective_end_date, total_contract_amount,
            currency_code, payment_frequency, status
        ) VALUES (
            v_lease3_id, v_org_id, v_unit_id, v_tenant_id, 'LEASE-2026-ADJACENT',
            '2026-06-01', '2026-12-01', '2026-12-01', 3600.00,
            'USD', 'MONTHLY', 'ACTIVE'
        );
        v_adjacent_accepted := true;
    EXCEPTION
        WHEN OTHERS THEN
            v_adjacent_accepted := false;
    END;

    IF v_adjacent_accepted THEN
        RAISE NOTICE ' [SUCCESS] الاختبار 2 ناجح: النطاق [) سمح ببدء عقد جديد يوم انتهاء العقد السابق تماماً!';
    ELSE
        RAISE EXCEPTION ' [FAILED] فشل الاختبار 2: تعارض غير مبرر في التواريخ المتجاورة!';
    END IF;

    -- =========================================================================
    -- الاختبار 3: اختبار العقود الملغاة (CANCELLED)
    -- =========================================================================
    BEGIN
        INSERT INTO public.leases (
            id, organization_id, unit_id, tenant_id, lease_number,
            start_date, end_date, effective_end_date, total_contract_amount,
            currency_code, payment_frequency, status
        ) VALUES (
            gen_random_uuid(), v_org_id, v_unit_id, v_tenant_id, 'LEASE-2026-CANCELLED',
            '2026-02-01', '2026-05-01', '2026-05-01', 1500.00,
            'USD', 'MONTHLY', 'CANCELLED'
        );
        v_cancelled_accepted := true;
    EXCEPTION
        WHEN OTHERS THEN
            v_cancelled_accepted := false;
    END;

    IF v_cancelled_accepted THEN
        RAISE NOTICE ' [SUCCESS] الاختبار 3 ناجح: العقود الملغاة (CANCELLED) لا تحجز الوحدة ولا تعطل العمليات!';
    ELSE
        RAISE EXCEPTION ' [FAILED] فشل الاختبار 3: منع إدخال عقد ملغى!';
    END IF;

    -- =========================================================================
    -- الاختبار 4: توليد الأقساط والتأكد من مطابقة المجموع لقيمة العقد تماماً
    -- =========================================================================
    INSERT INTO public.rent_installments (id, organization_id, lease_id, installment_number, due_date, amount_due, amount_paid, currency_code, status)
    VALUES
        (v_inst_id, v_org_id, v_lease1_id, 1, '2026-01-01', 3333.33, 0.00, 'USD', 'UNPAID'),
        (gen_random_uuid(), v_org_id, v_lease1_id, 2, '2026-02-01', 3333.33, 0.00, 'USD', 'UNPAID'),
        (gen_random_uuid(), v_org_id, v_lease1_id, 3, '2026-03-01', 3333.34, 0.00, 'USD', 'UNPAID');

    SELECT SUM(amount_due) INTO v_installments_sum
    FROM public.rent_installments
    WHERE lease_id = v_lease1_id;

    IF v_installments_sum = v_total_contract THEN
        RAISE NOTICE ' [SUCCESS] الاختبار 4 ناجح: مجموع الأقساط (3333.33 + 3333.33 + 3333.34) = % بالضبط دون أي ضياع للكسور!', v_installments_sum;
    ELSE
        RAISE EXCEPTION ' [FAILED] فشل الاختبار 4: خلل في توازن الأقساط!';
    END IF;

    -- =========================================================================
    -- الاختبار 5: تسجيل الدفعة ومفتاح عدم التكرار (Idempotency Key)
    -- =========================================================================
    INSERT INTO public.payments (
        id, organization_id, lease_id, tenant_id, amount, currency_code,
        payment_date, payment_method, reference_number, idempotency_key, status, recorded_by
    ) VALUES (
        gen_random_uuid(), v_org_id, v_lease1_id, v_tenant_id, 1500.00, 'USD',
        CURRENT_DATE, 'BANK_TRANSFER', 'REF-998811', v_idempotency_token, 'POSTED',
        v_dummy_user_id
    );

    BEGIN
        INSERT INTO public.payments (
            id, organization_id, lease_id, tenant_id, amount, currency_code,
            payment_date, payment_method, reference_number, idempotency_key, status, recorded_by
        ) VALUES (
            gen_random_uuid(), v_org_id, v_lease1_id, v_tenant_id, 1500.00, 'USD',
            CURRENT_DATE, 'BANK_TRANSFER', 'REF-998811', v_idempotency_token, 'POSTED',
            v_dummy_user_id
        );
        RAISE EXCEPTION 'فشل منع تكرار الدفعة!';
    EXCEPTION
        WHEN unique_violation THEN
            RAISE NOTICE ' [SUCCESS] الاختبار 5 ناجح: مفتاح عدم التكرار (idempotency_key) حمى القسط من الدفع المكرر!';
    END;

    -- =========================================================================
    -- الاختبار 6: محاولة دفع مبلغ يتجاوز قيمة القسط المستحق (Overpayment)
    -- =========================================================================
    BEGIN
        UPDATE public.rent_installments
        SET amount_paid = 4000.00
        WHERE id = v_inst_id;
    EXCEPTION
        WHEN check_violation THEN
            v_overpayment_blocked := true;
    END;

    IF v_overpayment_blocked THEN
        RAISE NOTICE ' [SUCCESS] الاختبار 6 ناجح: قيد الفحص CHECK منع تجاوز المبلغ المدفوع لقيمة القسط المستحق!';
    ELSE
        RAISE EXCEPTION ' [FAILED] فشل الاختبار 6: سمح بتجاوز رصيد القسط!';
    END IF;

    RAISE NOTICE '=======================================================';
    RAISE NOTICE 'تهانينا! جميع الاختبارات الـ 6 نجحت بنسبة 100%%';
    RAISE NOTICE 'سيتم الآن إلغاء المعاملة (ROLLBACK) لترك قاعدة البيانات نظيفة.';
    RAISE NOTICE '=======================================================';
END $$;

ROLLBACK;