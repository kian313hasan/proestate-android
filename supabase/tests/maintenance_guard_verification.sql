-- ==============================================================================
-- ProEstate — Verification for Migration 007 (Isolated transaction, ROLLBACK)
-- ==============================================================================
BEGIN;

DO $$
DECLARE
    v_org      UUID := gen_random_uuid();
    v_owner    UUID := gen_random_uuid();
    v_property UUID := gen_random_uuid();
    v_unit     UUID := gen_random_uuid();
    v_tenant   UUID := gen_random_uuid();
    v_lease    UUID := gen_random_uuid();
    v_blocked  BOOLEAN;
BEGIN
    INSERT INTO public.organizations (id, name, default_currency)
    VALUES (v_org, 'Guard test org', 'USD');

    INSERT INTO public.owners (id, organization_id, full_name)
    VALUES (v_owner, v_org, 'Guard Owner');

    INSERT INTO public.properties (id, organization_id, owner_id, name)
    VALUES (v_property, v_org, v_owner, 'Guard Building');

    INSERT INTO public.units (id, organization_id, property_id, unit_number, operational_status)
    VALUES (v_unit, v_org, v_property, 'G-1', 'UNDER_MAINTENANCE');

    INSERT INTO public.tenants (id, organization_id, full_name)
    VALUES (v_tenant, v_org, 'Guard Tenant');

    -- 1) عقد ACTIVE على وحدة تحت الصيانة -> مرفوض
    v_blocked := false;
    BEGIN
        INSERT INTO public.leases (
            id, organization_id, unit_id, tenant_id, lease_number,
            start_date, end_date, effective_end_date, total_contract_amount, status
        ) VALUES (
            v_lease, v_org, v_unit, v_tenant, 'G-ACTIVE-1',
            '2030-01-01', '2031-01-01', '2031-01-01', 1200.00, 'ACTIVE'
        );
    EXCEPTION WHEN raise_exception THEN
        IF SQLERRM LIKE '%UNIT_UNDER_MAINTENANCE%' THEN v_blocked := true; END IF;
    END;
    IF NOT v_blocked THEN
        RAISE EXCEPTION '[FAILED] Test 1: lease on maintenance unit was not blocked';
    END IF;
    RAISE NOTICE '[SUCCESS] Test 1: ACTIVE lease on UNDER_MAINTENANCE unit is blocked';

    -- 2) عقد DRAFT على نفس الوحدة -> مسموح (لا يحجز الوحدة)
    INSERT INTO public.leases (
        id, organization_id, unit_id, tenant_id, lease_number,
        start_date, end_date, effective_end_date, total_contract_amount, status
    ) VALUES (
        gen_random_uuid(), v_org, v_unit, v_tenant, 'G-DRAFT-1',
        '2030-01-01', '2031-01-01', '2031-01-01', 1200.00, 'DRAFT'
    );
    RAISE NOTICE '[SUCCESS] Test 2: DRAFT lease is allowed';

    -- 3) بعد إتاحة الوحدة -> العقد ACTIVE مسموح
    UPDATE public.units SET operational_status = 'AVAILABLE' WHERE id = v_unit;
    INSERT INTO public.leases (
        id, organization_id, unit_id, tenant_id, lease_number,
        start_date, end_date, effective_end_date, total_contract_amount, status
    ) VALUES (
        v_lease, v_org, v_unit, v_tenant, 'G-ACTIVE-2',
        '2030-01-01', '2031-01-01', '2031-01-01', 1200.00, 'ACTIVE'
    );
    RAISE NOTICE '[SUCCESS] Test 3: ACTIVE lease on AVAILABLE unit is allowed';

    -- 4) تحويل وحدة لها عقد نشط/قادم إلى الصيانة -> مرفوض (Part B)
    v_blocked := false;
    BEGIN
        UPDATE public.units SET operational_status = 'UNDER_MAINTENANCE' WHERE id = v_unit;
    EXCEPTION WHEN raise_exception THEN
        IF SQLERRM LIKE '%UNIT_HAS_ACTIVE_LEASE%' THEN v_blocked := true; END IF;
    END;
    IF NOT v_blocked THEN
        RAISE EXCEPTION '[FAILED] Test 4: maintenance on leased unit was not blocked';
    END IF;
    RAISE NOTICE '[SUCCESS] Test 4: leased unit cannot be set UNDER_MAINTENANCE';

    -- 5) بعد إنهاء العقد (TERMINATED) -> الصيانة مسموحة، وإنهاء العقد لا يتأثر بالـ Trigger
    UPDATE public.leases
    SET status = 'TERMINATED', effective_end_date = start_date
    WHERE id = v_lease;
    UPDATE public.units SET operational_status = 'UNDER_MAINTENANCE' WHERE id = v_unit;
    RAISE NOTICE '[SUCCESS] Test 5: terminated lease no longer blocks maintenance';

    RAISE NOTICE 'All 5 maintenance guard tests passed. ROLLBACK follows.';
END $$;

ROLLBACK;