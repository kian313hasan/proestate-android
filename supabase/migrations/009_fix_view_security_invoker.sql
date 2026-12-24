-- ==============================================================================
-- ProEstate — Migration 009: Fix units_with_occupancy view security
-- Problem: Plain view bypasses RLS (security_invoker defaults to false in PG < 15).
-- In PG 15+, security_invoker = true makes the view respect the querying user's RLS.
-- This migration recreates the view with security_invoker = true.
-- ==============================================================================

-- Drop and recreate view with security_invoker = true
DROP VIEW IF EXISTS public.units_with_occupancy;

CREATE VIEW public.units_with_occupancy
WITH (security_invoker = true) AS
SELECT
    u.id,
    u.organization_id,
    u.property_id,
    p.name AS property_name,
    u.unit_number,
    u.unit_type,
    u.floor_number,
    u.bedrooms,
    u.bathrooms,
    u.area_sqm,
    u.default_rent_amount,
    u.operational_status,
    CASE
        WHEN u.operational_status = 'UNDER_MAINTENANCE' THEN 'UNDER_MAINTENANCE'::unit_occupancy_status_enum
        WHEN EXISTS (
            SELECT 1
            FROM public.leases l
            WHERE l.unit_id = u.id
              AND l.organization_id = u.organization_id
              AND l.status = 'ACTIVE'
              AND CURRENT_DATE >= l.start_date
              AND CURRENT_DATE < l.effective_end_date
        ) THEN 'OCCUPIED'::unit_occupancy_status_enum
        WHEN EXISTS (
            SELECT 1
            FROM public.leases l
            WHERE l.unit_id = u.id
              AND l.organization_id = u.organization_id
              AND l.status = 'ACTIVE'
              AND l.start_date > CURRENT_DATE
        ) THEN 'RESERVED_FUTURE'::unit_occupancy_status_enum
        ELSE 'VACANT'::unit_occupancy_status_enum
    END AS computed_occupancy_status,
    u.created_at
FROM public.units u
JOIN public.properties p ON p.id = u.property_id AND p.organization_id = u.organization_id;

-- Grant SELECT to authenticated users (RLS on base tables will enforce org isolation)
GRANT SELECT ON public.units_with_occupancy TO authenticated;

-- Rollback note:
-- DROP VIEW IF EXISTS public.units_with_occupancy;
-- Recreate without WITH (security_invoker = true) if needed for older PG versions.