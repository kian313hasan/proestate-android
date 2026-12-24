-- ==============================================================================
-- ProEstate — Migration 007: Unit Maintenance <-> Lease Guards
-- Part A (مطلوب): منع تفعيل عقد على وحدة تحت الصيانة (يغطي الـ RPC والإدراج المباشر).
-- Part B (اختياري): منع تحويل وحدة لها عقد نشط/قادم إلى الصيانة.
-- لا يغيّر أي جدول أو عمود أو سياسة RLS، ولا يعدّل البيانات الموجودة.
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- Part A: leases BEFORE INSERT/UPDATE
-- يُفحص فقط عند "تفعيل" عقد: INSERT بحالة ACTIVE، أو انتقال إلى ACTIVE، أو تغيير الوحدة
-- لعقد ACTIVE. تحديثات العقود الموجودة (مثل الإنهاء TERMINATED) لا تتأثر.
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.guard_lease_unit_availability()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_check  BOOLEAN := false;
    v_status unit_operational_status_enum;
BEGIN
    IF NEW.status = 'ACTIVE' THEN
        IF TG_OP = 'INSERT' THEN
            v_check := true;
        ELSE
            v_check := (OLD.status IS DISTINCT FROM 'ACTIVE')
                    OR (OLD.unit_id IS DISTINCT FROM NEW.unit_id);
        END IF;
    END IF;

    IF v_check THEN
        -- FOR SHARE يمنع تغيير حالة الوحدة بالتزامن حتى انتهاء هذه المعاملة
        SELECT operational_status INTO v_status
        FROM public.units
        WHERE id = NEW.unit_id
          AND organization_id = NEW.organization_id
        FOR SHARE;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'UNIT_NOT_FOUND: unit does not exist in this organization';
        END IF;

        IF v_status = 'UNDER_MAINTENANCE' THEN
            RAISE EXCEPTION 'UNIT_UNDER_MAINTENANCE: unit is under maintenance and cannot be leased';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_guard_lease_unit_availability ON public.leases;
CREATE TRIGGER trg_guard_lease_unit_availability
BEFORE INSERT OR UPDATE OF status, unit_id ON public.leases
FOR EACH ROW EXECUTE FUNCTION public.guard_lease_unit_availability();

-- ------------------------------------------------------------------------------
-- Part B (اختياري): units BEFORE UPDATE OF operational_status
-- نفس تعريف التطبيق لـ OCCUPIED/RESERVED_FUTURE: عقد ACTIVE وتاريخ نهايته الفعلي بعد اليوم.
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.guard_unit_maintenance_with_active_lease()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
BEGIN
    IF NEW.operational_status = 'UNDER_MAINTENANCE'
       AND OLD.operational_status IS DISTINCT FROM 'UNDER_MAINTENANCE' THEN
        IF EXISTS (
            SELECT 1
            FROM public.leases l
            WHERE l.unit_id = NEW.id
              AND l.organization_id = NEW.organization_id
              AND l.status = 'ACTIVE'
              AND l.effective_end_date > CURRENT_DATE
        ) THEN
            RAISE EXCEPTION 'UNIT_HAS_ACTIVE_LEASE: unit has an active or upcoming lease and cannot be set under maintenance';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_guard_unit_maintenance ON public.units;
CREATE TRIGGER trg_guard_unit_maintenance
BEFORE UPDATE OF operational_status ON public.units
FOR EACH ROW EXECUTE FUNCTION public.guard_unit_maintenance_with_active_lease();

-- ------------------------------------------------------------------------------
-- للتراجع الكامل:
--   DROP TRIGGER IF EXISTS trg_guard_lease_unit_availability ON public.leases;
--   DROP TRIGGER IF EXISTS trg_guard_unit_maintenance ON public.units;
--   DROP FUNCTION IF EXISTS public.guard_lease_unit_availability();
--   DROP FUNCTION IF EXISTS public.guard_unit_maintenance_with_active_lease();
-- ------------------------------------------------------------------------------