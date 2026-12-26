# Database & Supabase Architecture

ProEstate uses **Supabase** (**PostgreSQL 15+**, GoTrue Auth, PostgREST Data API, and Storage bucket definitions) as its authoritative multi-tenant backend. Schema evolution is captured in `15` immutable SQL migrations under [supabase/migrations/](../supabase/migrations/).

---

## 1. Schema Overview

- **Extensions (`2`):** `pgcrypto`, `btree_gist` (PostgreSQL 15+ is required for `WITH (security_invoker = true)` on views).
- **Enums (`14`):** `org_role_enum`, `property_type_enum`, `unit_type_enum`, `unit_operational_status_enum`, `unit_occupancy_status_enum`, `lease_status_enum`, `payment_frequency_enum`, `installment_status_enum`, `payment_method_enum`, `payment_status_enum`, `maintenance_priority_enum`, `maintenance_status_enum`, `entity_type_enum`, `audit_action_enum`.
- **Tables (`16`, all RLS-enabled):** `organizations`, `user_profiles`, `organization_memberships`, `owners`, `properties`, `units`, `tenants`, `leases`, `rent_installments`, `payments`, `payment_allocations`, `expenses`, `maintenance_requests`, `attachments`, `notifications`, `audit_logs`.
- **View (`1`):** `public.units_with_occupancy` (`WITH (security_invoker = true)` in migration `009`; `GRANT SELECT TO authenticated`).
- **Indexes:** `14` B-Tree indexes (`002`) + `1` GiST exclusion index (`004`).
- **Triggers (`6` on `5` tables):** `trg_audit_leases`, `trg_audit_payments`, `trg_audit_expenses`, `trg_audit_maintenance` (`AFTER INSERT OR UPDATE` -> `process_audit_log()`), `trg_guard_lease_unit_availability`, and `trg_guard_unit_maintenance`.
- **Storage bucket (`003`):** Private bucket `organization-files` (`public = false`). *(No upload/viewer UI is implemented in the Android app yet.)*

---

## 2. Multi-Tenant Entity-Relationship Diagram

Every tenant-scoped table uses composite `(id, organization_id)` unique keys and foreign keys to enforce organization consistency at the database layer.

```mermaid
erDiagram
    organizations ||--o{ organization_memberships : has
    user_profiles ||--o{ organization_memberships : holds
    organizations ||--o{ owners : owns
    organizations ||--o{ properties : contains
    owners ||--o{ properties : owns
    properties ||--o{ units : contains
    organizations ||--o{ tenants : registers
    units ||--o{ leases : leased_via
    tenants ||--o{ leases : signs
    leases ||--o{ rent_installments : generates
    leases ||--o{ payments : receives
    payments ||--o{ payment_allocations : splits
    rent_installments ||--o{ payment_allocations : settles
    properties ||--o{ expenses : incurs
    units ||--o{ expenses : optional_unit
    units ||--o{ maintenance_requests : has
    tenants ||--o{ maintenance_requests : optional_tenant
    organizations ||--o{ attachments : stores_meta
    organizations ||--o{ notifications : scopes
    organizations ||--o{ audit_logs : logs
```

---

## 3. Immutable Migration Sequence (`001`–`015`)

Applied migrations **`001` through `015` must never be edited**. Any future schema, trigger, RLS, or RPC modification must be added as a new numbered migration (`016+`).

| # | Migration File | Purpose |
|---|---|---|
| `001` | `001_extensions_and_enums.sql` | Enable extensions (`pgcrypto`, `btree_gist`) and define core PostgreSQL enums |
| `002` | `002_core_tables_and_indexes.sql` | Create the `16` public tables, composite `(id, organization_id)` FKs, check constraints, and `14` B-Tree indexes |
| `003` | `003_security_helper_functions_and_rls.sql` | Define `is_org_member` / `has_org_role`, enable RLS on all `16` tables, create initial policies, and create private bucket `organization-files` |
| `004` | `004_lease_overlap_and_occupancy_logic.sql` | Add `unit_occupancy_status_enum`, GiST lease overlap exclusion (`[start_date, effective_end_date)`), and initial `units_with_occupancy` view |
| `005` | `005_audit_triggers_and_notifications_fn.sql` | Create `process_audit_log()`, attach `AFTER INSERT OR UPDATE` audit triggers on `4` tables, and add `generate_due_notifications` |
| `006` | `006_financial_and_lease_rpc_functions.sql` | Create initial RPCs for dashboard summary, lease activation, payment recording, and payment voiding |
| `007` | `007_unit_maintenance_lease_guard.sql` | Add bidirectional triggers preventing active leases on maintenance units and maintenance toggles on leased units |
| `008` | `008_fix_audit_trigger_enum_comparison.sql` | Cast `status` comparisons to `TEXT` inside `process_audit_log()` |
| `009` | `009_fix_view_security_invoker.sql` | Recreate `units_with_occupancy` with `WITH (security_invoker = true)` |
| `010` | `010_create_organization_atomic.sql` | Add atomic `create_organization_with_admin` RPC assigning creator as `ORG_ADMIN` |
| `011` | `011_add_payment_date_to_rpc.sql` | Add optional `p_payment_date` parameter and date checks to `record_installment_payment` |
| `012` | `012_fix_dashboard_maintenance_count.sql` | Fix maintenance unit counting logic in `get_dashboard_summary` |
| `013` | `013_terminate_lease_rpc.sql` | Add atomic `terminate_lease` RPC clamping `effective_end_date` and cancelling future `UNPAID` installments |
| `014` | `014_fix_direct_write_policies.sql` | Drop direct client write policies on `rent_installments`, `payments`, and `payment_allocations` (RPC-only writes) |
| `015` | `015_fix_rpc_overloads_and_rls.sql` | Consolidate `create_and_activate_lease`, drop legacy 6-arg `record_installment_payment`, add self-insert policy on `user_profiles`, and require `is_org_member` in `generate_due_notifications` |

---

## 4. `SECURITY DEFINER` Functions & RPC Contracts

All `9` callable functions (`2` helpers + `7` RPCs) execute with `SECURITY DEFINER`, `SET search_path = public, pg_temp`, revoke execution from `PUBLIC` and `anon`, and grant `EXECUTE` only to `authenticated`.

| Function | Exact Final Parameter Signature | Returns | Role Guard | Final Migration |
|---|---|---|---|---|
| `is_org_member` | `(target_org_id UUID)` | `BOOLEAN` | Active membership check | `003` |
| `has_org_role` | `(target_org_id UUID, allowed_roles org_role_enum[])` | `BOOLEAN` | Active membership + role | `003` |
| `create_organization_with_admin` | `(p_name TEXT, p_default_currency VARCHAR(3) DEFAULT 'USD')` | `JSONB` | `auth.uid() IS NOT NULL` | `010` |
| `get_dashboard_summary` | `(p_org_id UUID)` | `JSONB` | `is_org_member` | `012` |
| `generate_due_notifications` | `(p_org_id UUID)` | `INT` | `is_org_member` | `015` |
| `create_and_activate_lease` | `(p_org_id UUID, p_unit_id UUID, p_tenant_id UUID, p_lease_number TEXT, p_start_date DATE, p_end_date DATE, p_total_amount NUMERIC(12,2), p_deposit NUMERIC(12,2), p_currency VARCHAR(3), p_frequency public.payment_frequency_enum)` | `JSONB` | `ORG_ADMIN`, `PROPERTY_MANAGER` | `015` |
| `terminate_lease` | `(p_org_id UUID, p_lease_id UUID)` | `JSONB` | `ORG_ADMIN`, `PROPERTY_MANAGER` | `013` |
| `record_installment_payment` | `(p_org_id UUID, p_installment_id UUID, p_amount NUMERIC(12,2), p_payment_method payment_method_enum, p_reference_number TEXT, p_idempotency_key UUID, p_payment_date DATE DEFAULT NULL)` | `JSONB` | `ORG_ADMIN`, `ACCOUNTANT` | `011`, `015` |
| `void_payment` | `(p_org_id UUID, p_payment_id UUID, p_void_reason TEXT)` | `JSONB` | `ORG_ADMIN`, `ACCOUNTANT` | `006` |

---

## 5. Role-Based RLS Matrix (`TO authenticated`; `anon` Denied)

Legend: `S` = `SELECT`, `I` = `INSERT`, `U` = `UPDATE`, `D` = `DELETE`. Roles: `OA` = `ORG_ADMIN`, `PM` = `PROPERTY_MANAGER`, `ACC` = `ACCOUNTANT`, `MS` = `MAINTENANCE_STAFF`, `RO` = `READ_ONLY`.

| Table / Bucket | OA | PM | ACC | MS | RO | Key Notes |
|---|---|---|---|---|---|---|
| `organizations` | `S, I, U` | `S, I` | `S, I` | `S, I` | `S, I` | `org_insert` uses `WITH CHECK (true)` |
| `user_profiles` | `S*, I(self), U(self)` | `S*, I(self), U(self)` | `S*, I(self), U(self)` | `S*, I(self), U(self)` | `S*, I(self), U(self)` | Self-insert added in `015`; `S*` checks shared org membership |
| `organization_memberships` | `S, I, U, D` | `S` | `S` | `S` | `S` | Admins manage org memberships |
| `owners`, `properties`, `units`, `tenants`, `leases` | `S, I, U, D` | `S, I, U, D` | `S` | `S` | `S` | Direct writes retained on `leases` |
| `rent_installments`, `payments`, `payment_allocations` | `S` | `S` | `S` | `S` | `S` | RPC-only writes (`014`) |
| `expenses` | `S, I, U, D` | `S` | `S, I, U, D` | `S` | `S` | See `008` trigger caveat below |
| `maintenance_requests` | `S, I, U, D` | `S, I, U, D` | `S` | `S, I, U, D` | `S` | `FOR ALL` grants `MS` delete |
| `attachments` | `S, I` | `S, I` | `S, I` | `S, I` | **`S, I`** | Uses `is_org_member` (permits `RO`) |
| `notifications` | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | Scoped to `user_id = auth.uid()` |
| **`audit_logs`** | **`S`** | **—** | **—** | **—** | **`S`** | **Immutable; trigger-only inserts** |
| `storage.objects` (`organization-files`) | `S, I` | `S, I` | `S, I` | `S, I` | **`S, I`** | Uses `is_org_member` (permits `RO`) |

---

## 6. Key Database-Enforced Invariants

- **Non-overlapping leases (`004`):** GiST exclusion `exclude_overlapping_active_leases` forbids overlapping `daterange(start_date, effective_end_date, '[)')` intervals per `unit_id` for `ACTIVE`, `EXPIRED`, and `TERMINATED` leases. Adjacent leases sharing a boundary date are accepted.
- **Bidirectional maintenance guards (`007`):** Blocks activating a lease on an `UNDER_MAINTENANCE` unit (`UNIT_UNDER_MAINTENANCE`) and blocks toggling an actively leased unit into maintenance (`UNIT_HAS_ACTIVE_LEASE`).
- **Rounding integrity (`015`):** `create_and_activate_lease` assigns any division remainder to the final installment so the sum equals `total_contract_amount`, anchoring due dates to `p_start_date` to avoid end-of-month drift.
- **Overpayment protection (`002`, `011`):** Checked via `FOR UPDATE` row locking in `record_installment_payment` and database check constraint `chk_amount_paid`.

---

## 7. Verification Status & Known SQL Caveats

- **Clean-room replay status:** Sequential execution of `supabase/migrations/001`–`015` against a brand-new empty PostgreSQL 15+ / Supabase database has **not** been verified in this audit.
- **Non-idempotent migration `003`:** Policies in `003` do not include `DROP POLICY IF EXISTS`, so re-running `003` on an already-initialized database fails.
- **Open SQL defects documented for a future migration (`016+`):**
  1. `008_fix_audit_trigger_enum_comparison.sql`: `process_audit_log()` references `OLD.status` on `UPDATE` in the generic `ELSE` branch, which fails on `expenses` (no `status` column).
  2. `011_add_payment_date_to_rpc.sql`: `record_installment_payment()` does not reject installments whose status is `'CANCELLED'`.
  3. `002_core_tables_and_indexes.sql`: Composite FKs `(unit_id, organization_id)` on `expenses` and `(tenant_id, organization_id)` on `maintenance_requests` specify `ON DELETE SET NULL`, which conflicts with `NOT NULL organization_id`.
  4. `003` / `015`: `READ_ONLY` is permitted by `is_org_member` on `attachments_insert`, `storage_org_isolation_insert`, and `generate_due_notifications`.
  5. `003`: `notif_user` checks `user_id = auth.uid()` without checking `is_org_member(organization_id)`, and `user_profiles_select` does not verify `m2.is_active = true`.
  6. `003`: `org_insert` uses `WITH CHECK (true)`, and `014` leaves broad direct-write policies on `leases`, `expenses`, and `maintenance_requests`.
  7. Timezone boundary: `CURRENT_DATE` evaluates in UTC while Android uses device-local `LocalDate.now()`, which can diverge near midnight in `UTC+` timezones.
- **SQL test scripts:** See [testing-and-verification.md](testing-and-verification.md) for the exact scope of `maintenance_guard_verification.sql` and `rls_and_overlap_verification.sql`.
