-- ==============================================================================
-- ProEstate — Migration 012: Fix dashboard summary - UNDER_MAINTENANCE not vacant
-- Problem: get_dashboard_summary counts total_units - occupied_units as vacant,
-- but units with operational_status = 'UNDER_MAINTENANCE' are not available for rent.
-- Fix: Subtract UNDER_MAINTENANCE units from vacant count.
-- Also: Add maintenance_units_count to response for UI transparency.
-- ==============================================================================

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
    v_maintenance_units INT := 0;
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

    SELECT COUNT(*) INTO v_maintenance_units
    FROM public.units
    WHERE organization_id = p_org_id AND operational_status = 'UNDER_MAINTENANCE';

    -- Vacant = total - occupied - under_maintenance (not available for rent)
    v_vacant_units := GREATEST(0, v_total_units - v_occupied_units - v_maintenance_units);

    IF v_total_units > 0 THEN
        -- Occupancy rate based on rentable units (total - maintenance)
        v_occupancy_rate := ROUND((v_occupied_units::NUMERIC / GREATEST(1, v_total_units - v_maintenance_units)::NUMERIC) * 100, 2);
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
        'maintenanceUnits', v_maintenance_units,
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

-- Grant execute to authenticated users only
REVOKE ALL ON FUNCTION public.get_dashboard_summary(UUID) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.get_dashboard_summary(UUID) TO authenticated;

-- Rollback note:
-- DROP FUNCTION IF EXISTS public.get_dashboard_summary(UUID);
-- Recreate previous version if needed.