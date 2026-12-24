-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 004: Lease Overlap GIST Constraint & Dynamic Unit Occupancy
-- ==============================================================================

-- 1. تعريف نوع حالة إشغال الوحدة المحسوبة
DO $$ BEGIN
    CREATE TYPE unit_occupancy_status_enum AS ENUM (
        'VACANT',
        'OCCUPIED',
        'RESERVED_FUTURE',
        'UNDER_MAINTENANCE'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 2. إضافة قيد الاستبعاد لمنع ازدواجية تأجير الوحدة لنفس الفترة
-- يستخدم النطاق نصف المفتوح '[)' حيث end_date غير مشمول كليلة إشغال، مما يسمح ببدء عقد جديد يوم تسليم العقد السابق
ALTER TABLE public.leases
DROP CONSTRAINT IF EXISTS exclude_overlapping_active_leases;

ALTER TABLE public.leases
ADD CONSTRAINT exclude_overlapping_active_leases
EXCLUDE USING gist (
    unit_id WITH =,
    daterange(start_date, effective_end_date, '[)') WITH &&
)
WHERE (status IN ('ACTIVE', 'EXPIRED', 'TERMINATED'));

-- 3. إنشاء View لاحتساب حالة الإشغال الفعلية لكل وحدة بدقة وبناءً على تاريخ اليوم
CREATE OR REPLACE VIEW public.units_with_occupancy AS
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