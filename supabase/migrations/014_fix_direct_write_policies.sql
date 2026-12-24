-- ==============================================================================
-- ProEstate — Migration 014: Remove direct-write policies for RPC-only tables
-- Problem: installments_write (ALL for ACCOUNTANT/ORG_ADMIN), payments_update,
-- payment_allocations_insert allow direct client writes bypassing RPC invariants.
-- App only writes these tables through SECURITY DEFINER RPCs:
--   - rent_installments: record_installment_payment (updates), terminate_lease (cancels)
--   - payments: record_installment_payment (inserts), void_payment (updates to VOIDED)
--   - payment_allocations: record_installment_payment (inserts)
-- Solution: Drop direct write policies, keep SELECT only. RPCs run as SECURITY DEFINER
-- and bypass RLS, so they remain the only write path.
-- ==============================================================================

-- rent_installments: drop installments_write (ALL), keep installments_select
DROP POLICY IF EXISTS installments_write ON public.rent_installments;

-- payments: drop payments_insert, payments_update; keep payments_select
DROP POLICY IF EXISTS payments_insert ON public.payments;
DROP POLICY IF EXISTS payments_update ON public.payments;

-- payment_allocations: drop payment_allocations_insert; keep payment_allocations_select
DROP POLICY IF EXISTS payment_allocations_insert ON public.payment_allocations;

-- Note: expenses_write is kept because app directly inserts expenses (recordExpense)
-- maint_write is kept because app directly updates maintenance_requests
-- leases_write is kept because app directly updates leases (though terminate_lease now uses RPC)
-- units_write, properties_write, owners_write, tenants_write are kept for direct management

-- Rollback note:
-- Recreate the dropped policies if needed:
-- CREATE POLICY installments_write ON public.rent_installments FOR ALL TO authenticated
--   USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]))
--   WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]));
-- CREATE POLICY payments_insert ON public.payments FOR INSERT TO authenticated
--   WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]));
-- CREATE POLICY payments_update ON public.payments FOR UPDATE TO authenticated
--   USING (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]))
--   WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]));
-- CREATE POLICY payment_allocations_insert ON public.payment_allocations FOR INSERT TO authenticated
--   WITH CHECK (public.has_org_role(organization_id, ARRAY['ORG_ADMIN','ACCOUNTANT']::org_role_enum[]));