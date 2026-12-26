# ProEstate — Technical Reference

> **Document Role:** Engineering reference for **ProEstate** (`com.proestate.app`), describing the application architecture, features, database schema, build configuration, security controls, and setup.

---

## Table of Contents

1. [Identity](#1-identity)
2. [Architecture](#2-architecture)
3. [Project Structure Summary](#3-project-structure-summary)
4. [Features](#4-features)
5. [Business Rules](#5-business-rules)
6. [UI / UX](#6-ui--ux)
7. [Data and Database](#7-data-and-database)
8. [Networking and Configuration](#8-networking-and-configuration)
9. [Build and Dependencies](#9-build-and-dependencies)
10. [Security Controls](#10-security-controls)
11. [Testing](#11-testing)
12. [Performance Characteristics](#12-performance-characteristics)
13. [Development Environment](#13-development-environment)
14. [Installation and Setup](#14-installation-and-setup)
15. [Known Issues and Technical Limitations](#15-known-issues-and-technical-limitations)
16. [Future Roadmap (Planned)](#16-future-roadmap-planned)

---

## 1. Identity

| Attribute | Value |
|---|---|
| Product Name | ProEstate |
| Application ID / Namespace | `com.proestate.app` |
| Version | `versionCode = 1`, `versionName = "1.0"` |
| Project Structure | Single Gradle module (`:app`) |
| Platform | Native Android (Kotlin, Jetpack Compose, Material 3) |
| Backend | Supabase (GoTrue Auth, PostgREST Data API, PostgreSQL 15+, Storage bucket definition) |
| Supported Languages | Arabic (`ar`, RTL), Persian (`fa`, RTL), English (`en`, LTR) — Latin digits enforced (`nu=latn`) |
| Supported Android Versions | `minSdk = 26` (Android 8.0), `compileSdk = 35`, `targetSdk = 35` (Android 15) |
| Roles (`org_role_enum`) | `ORG_ADMIN`, `PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, `READ_ONLY` |
| Purpose | Multi-tenant real-estate portfolio, lease, installment, payment, expense, maintenance, and audit-log management |
| License | MIT ([LICENSE](../LICENSE)) |

Related documentation: [README.md](../README.md), [CONTRIBUTING.md](../CONTRIBUTING.md), [Documentation Hub](README.md), [Architecture Guide](architecture.md), [Database Architecture](database-architecture.md), [Setup & Troubleshooting](setup-and-troubleshooting.md), [Testing & Verification](testing-and-verification.md), [AI Usage](ai-usage.md), [02_Architecture_and_Design.md](02_Architecture_and_Design.md) (Arabic), [04_User_Manual.md](04_User_Manual.md) (Arabic).

---

## 2. Architecture

### 2.1 Layered Design

ProEstate uses a four-layer MVVM architecture inside `:app`:

- **Entry points (`com.proestate.app`):** [ProEstateApplication.kt](../app/src/main/java/com/proestate/app/ProEstateApplication.kt) initializes the lazy DI container; [MainActivity.kt](../app/src/main/java/com/proestate/app/MainActivity.kt) hosts the Compose UI tree and all 8 ViewModels.
- **`core/` (11 files):** Manual DI (`AppContainer`, `AppViewModelProvider`), Supabase client factory (`SupabaseClientFactory`), localization (`AppLanguage`, `LocaleManager`), and shared utilities (`AppResult`, `CurrencyFormatter`, `DateFormatter`, `Logger`, `RolePermissions`, `UiText`).
- **`domain/` (15 files):** Domain models (`domain/model/*`), 7 repository interfaces (`domain/repository/*`), and `FinancialValidator.kt`.
- **`data/` (15 files):** Local session preferences (`PreferencesDataStore`), 6 `@Serializable` DTO files, `DtoMappers.kt`, and 7 Supabase/DataStore repository implementations.
- **`ui/` (38 files):** Material 3 theme (`ui/theme/`), route constants (`ProEstateDestinations.kt`), 10 shared component files (`ui/components/`), and 10 feature screen packages (`ui/screens/`, containing 8 ViewModels and 15 screen composables).

### 2.2 Dependency Injection, State & Tenant Isolation

- **DI:** Manual constructor injection via `by lazy` singletons in [AppContainer.kt](../app/src/main/java/com/proestate/app/core/di/AppContainer.kt) and [AppViewModelProvider.kt](../app/src/main/java/com/proestate/app/core/di/AppViewModelProvider.kt).
- **State management:** Unidirectional `MutableStateFlow` to `StateFlow` across all 8 ViewModels (`Auth`, `Dashboard`, `Property`, `Lease`, `Finance`, `Maintenance`, `Notifications`, `Settings`), collected in Compose via `collectAsState()`.
- **Tenant isolation:** On sign-out or organization switch, `MainActivity.clearFeatureViewModels()` calls `clearState()` on all 7 feature ViewModels, cancelling active read `Job` handles and resetting UI state.

### 2.3 Navigation

Routing is managed directly with Compose state inside [MainActivity.kt](../app/src/main/java/com/proestate/app/MainActivity.kt) using route constants in [ProEstateDestinations.kt](../app/src/main/java/com/proestate/app/ui/navigation/ProEstateDestinations.kt):

1. **Auth/Organization Gate:** `isInitializing` -> `LoadingView`; `!isLoggedIn` -> `LoginScreen`; `activeOrganizationId == null` -> `OrganizationSetupScreen`; otherwise `MainAppShell`.
2. **5 Bottom Tabs (`BOTTOM_NAV_ITEMS`, `rememberSaveable` `selectedTab`):** Dashboard (`0`), Properties (`1`), Leases (`2`), Finance (`3`), More (`4`).
3. **8 Sub-Screens (`activeSubScreen` + `previousSubScreen`):** `AUDIT_LOGS_ROUTE`, `INSTALLMENTS_ROUTE`, `OWNERS_ROUTE`, `TENANTS_ROUTE`, `FINANCIAL_REPORT_ROUTE`, `MAINTENANCE_ROUTE`, `NOTIFICATIONS_ROUTE`, `SETTINGS_ROUTE`.
4. **Role Guard:** `effectiveSubScreen` restricts `AUDIT_LOGS_ROUTE` to roles allowed by `RolePermissions.canViewAuditLogs(userRole)` (`ORG_ADMIN` and `READ_ONLY`).
5. **Back Handling:** `BackHandler` pops open sub-screen, then selected property/lease detail, then returns to tab `0`.
6. **Cross-Tab Actions:** Dashboard quick actions set transient flags to open creation dialogs after switching tabs.

### 2.4 Data Flow

- **Flow:** `Screen` -> `ViewModel` -> `domain.repository.*` -> `data.repository.*Impl` -> Supabase Kotlin SDK `3.0.2` (`auth` / `postgrest.from` / `postgrest.rpc`) or `PreferencesDataStore` -> DTO -> `DtoMappers.kt` -> domain model -> `AppResult<T>` -> `UiState` (errors mapped through `backendErrorToUiText()`).
- **Parallel fetches:** List repositories fetch related tables in parallel `async` blocks and join them in memory.
- **Notifications:** Due installment and lease expiry notifications are generated synchronously on demand when `NotificationsScreen` loads.

---

## 3. Project Structure Summary

| Area | Count | Summary |
|---|---:|---|
| Root, Gradle, CI & config | `22` | Gradle wrapper (`gradlew`, `gradlew.bat`), `libs.versions.toml`, `gradle-daemon-jvm.properties`, `.gitattributes`, `.gitignore`, `android.yml`, `app/build.gradle.kts`, `proguard-rules.pro`, `AndroidManifest.xml`, `local.properties.example`, `design/icon_source.png`, `README.md`, `CONTRIBUTING.md`, `LICENSE` |
| Production Kotlin (`app/src/main/java`) | `81` | Entry (`2`), `core/` (`11`), `domain/` (`15`), `data/` (`15`), `ui/` (`38`) |
| Android resources (`app/src/main/res`) | `39` | `12` string XMLs (`440` keys x `3` locales), `colors.xml`, `themes.xml`, `3` XML configs, `2` adaptive icon XMLs, `20` mipmap PNGs |
| Automated tests (`app/src/test` + `androidTest`) | `24` | `22` unit-test suites + `FakeRepositories.kt` + `ExampleInstrumentedTest.kt` |
| Supabase (`supabase/`) | `17` | `15` migrations (`001`–`015`), `2` SQL verification scripts |
| Documentation (`docs/`) | `21` | `10` Markdown guides (`README.md`, `architecture.md`, `database-architecture.md`, `setup-and-troubleshooting.md`, `testing-and-verification.md`, `ai-usage.md`, `screenshots/README.md`, `PROJECT_FULL_REPORT.md`, `02_Architecture_and_Design.md`, `04_User_Manual.md`) + `11` genuine phone screenshots (`docs/screenshots/*.png`) |

---

## 4. Features

| Feature | Screen -> ViewModel -> Repository | Data Models / Tables / RPCs | Key Capabilities |
|---|---|---|---|
| **Authentication** | `LoginScreen` -> `AuthViewModel` -> `AuthRepositoryImpl` + `PreferencesRepositoryImpl` | `auth.signInWith(Email)`, `auth.signUpWith(Email)`, `resetPasswordForEmail`, `auth.signOut()`, `user_profiles`, DataStore | Email/password sign-in, sign-up, password reset dialog, session persistence, and sign-out |
| **Organizations** | `OrganizationSetupScreen` / `SettingsScreen` -> `AuthViewModel` -> `AuthRepositoryImpl` | `organization_memberships`, `organizations`, RPC `create_organization_with_admin` | Multi-organization listing, switching, and atomic creation with 3-letter currency code (`^[A-Z]{3}$`) |
| **Executive Dashboard** | `DashboardScreen` -> `DashboardViewModel` -> `DashboardRepositoryImpl` | `DashboardSummary`, RPC `get_dashboard_summary` | Occupancy percentage, unit breakdown, collected revenue, overdue total, expenses, NOI, and quick actions |
| **Financial Report** | `FinancialReportScreen` -> reads `dashboardState.summary` | `DashboardSummary` | Read-only financial and occupancy summary |
| **Owners** | `OwnersScreen` -> `PropertyViewModel` -> `PropertyRepositoryImpl` | `Owner`, table `owners` | Create and update property owners (standalone or inline during property creation) |
| **Properties** | `PropertiesScreen` -> `PropertyViewModel` -> `PropertyRepositoryImpl` | `Property`, tables `properties`, `owners`, `units` | Create and update properties across `BUILDING`, `VILLA`, `COMPOUND`, `COMMERCIAL_TOWER`, and `WAREHOUSE` types |
| **Units & Maintenance Toggle** | `PropertiesScreen` -> `PropertyViewModel` -> `PropertyRepositoryImpl` + `OperationsRepositoryImpl` | `UnitItem`, view `units_with_occupancy`, table `units` | Create and update units with decimal area and rent amounts, dynamic occupancy status, and bidirectional maintenance/lease guards |
| **Tenants** | `TenantsScreen` -> `LeaseViewModel` -> `LeaseRepositoryImpl` | `Tenant`, table `tenants` | Create and update tenants (standalone or inline during lease creation) |
| **Leases** | `LeasesScreen` -> `LeaseViewModel` -> `LeaseRepositoryImpl` + `PropertyRepositoryImpl` | `Lease`, `RentInstallment`, `LeaseTerminationResult`, RPCs `create_and_activate_lease`, `terminate_lease` | Atomic creation with automatic installment schedule generation, GiST overlap prevention, detail view, and early termination |
| **Rent Payments & Voiding** | `FinanceScreen` -> `FinanceViewModel` -> `FinanceRepositoryImpl` | `PaymentTransaction`, `RentInstallment`, RPCs `record_installment_payment`, `void_payment` | Full and partial payments with overpayment protection, payment methods (`CASH`, `BANK_TRANSFER`, `CHECK`), and voiding with reason |
| **Global Installments** | `InstallmentsGlobalScreen` -> `FinanceViewModel` -> `FinanceRepositoryImpl` | `RentInstallment`, `rent_installments`, RPC `record_installment_payment` | Filtering by status, property, and lease; quick-pay dialog; pull-to-refresh |
| **Expenses** | `FinanceScreen` -> `FinanceViewModel` -> `FinanceRepositoryImpl` | `Expense`, table `expenses` | Record operating expenses for an entire property or a specific unit |
| **Maintenance Requests** | `MaintenanceScreen` -> `MaintenanceViewModel` -> `OperationsRepositoryImpl` + `PropertyRepositoryImpl` | `MaintenanceRequest`, table `maintenance_requests` | Create requests with priority (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), transition status (`OPEN` -> `IN_PROGRESS` -> `RESOLVED`), and filter by status and priority |
| **Notifications** | `NotificationsScreen` -> `NotificationsViewModel` -> `OperationsRepositoryImpl` | `AppNotification`, RPC `generate_due_notifications`, table `notifications` | On-demand due installment and lease expiry alerts with deduplication and mark-as-read |
| **Audit Logs** | `AuditLogsScreen` -> `SettingsViewModel` -> `OperationsRepositoryImpl` | `AuditLogItem`, table `audit_logs` (`limit(100)`) | Immutable trigger-populated event log visible to `ORG_ADMIN` and `READ_ONLY` |
| **Settings & Localization** | `SettingsScreen` / `LoginScreen` -> `SettingsViewModel` -> `LocaleManager` | `AppLanguage`, `AppCompatDelegate` | Instant runtime switching between `en`, `ar`, and `fa` with RTL/LTR flipping and light/dark theme support |

---

## 5. Business Rules

### 5.1 Lease Non-Overlap & Lifecycle (`004`, `013`, `015`)
- **States:** `DRAFT`, `ACTIVE`, `EXPIRED` (computed on the client when `ACTIVE && effectiveEndDate < LocalDate.now()`), `TERMINATED`, `CANCELLED`.
- **GiST exclusion (`exclude_overlapping_active_leases`):** Enforces non-overlapping half-open intervals `daterange(start_date, effective_end_date, '[)')` per `unit_id` for `status IN ('ACTIVE', 'EXPIRED', 'TERMINATED')`. Adjacent leases sharing a boundary date are permitted.
- **Early termination (`terminate_lease`, `013`):** Clamps `effective_end_date = GREATEST(start_date, LEAST(CURRENT_DATE, end_date))` and cancels future `UNPAID` installments (`amount_paid = 0 AND due_date > v_effective_end`).

### 5.2 Installment Generation & Rounding (`015`)
- Duration is computed with PostgreSQL `AGE(p_end_date::TIMESTAMP, p_start_date::TIMESTAMP)`.
- Frequency increments: `MONTHLY` (`1 month`), `QUARTERLY` (`3 months`), `YEARLY` (`1 year`).
- `base = TRUNC(p_total_amount / count, 2)`, `remainder = p_total_amount - (base * count)`; the final installment absorbs the remainder so the total matches `p_total_amount`.
- Due dates anchor to `(p_start_date + ((i - 1) * step))::DATE` to avoid end-of-month drift.

### 5.3 Payments & Voiding (`006`, `011`, `014`)
- **Partial and full payments:** Allowed when `0 < p_amount <= (amount_due - amount_paid)`. Overpayment is rejected in the UI, inside `record_installment_payment` (`FOR UPDATE` lock + `OVERPAYMENT`), and by the database constraint `chk_amount_paid`.
- **RPC-only mutations (`014`):** Direct client writes to `rent_installments`, `payments`, and `payment_allocations` are removed; all updates flow through `SECURITY DEFINER` RPCs.
- **Voiding (`void_payment`, `006`):** Reverses payment allocations, recalculates installment balance and status, marks the payment `VOIDED` with `void_reason`, and writes an `audit_logs` `VOID` entry.

### 5.4 Maintenance Guards, Occupancy & Dashboard KPIs (`007`, `009`, `012`)
- Bidirectional triggers prevent activating a lease on an `UNDER_MAINTENANCE` unit (`UNIT_UNDER_MAINTENANCE`) and prevent marking a unit with an active future-ending lease as `UNDER_MAINTENANCE` (`UNIT_HAS_ACTIVE_LEASE`).
- Occupancy priority in `units_with_occupancy`: `UNDER_MAINTENANCE` -> `OCCUPIED` (`start_date <= CURRENT_DATE < effective_end_date`) -> `RESERVED_FUTURE` (`start_date > CURRENT_DATE`) -> `VACANT`.
- `get_dashboard_summary` computes `occupancyRatePercentage = occupied / GREATEST(1, total - maintenance) * 100`, `vacantUnits = GREATEST(0, total - occupied - maintenance)`, `netOperatingIncome = totalCollectedRevenue - totalExpenses`, and `totalOverdueAmount` over `status IN ('UNPAID', 'PARTIALLY_PAID') AND due_date < CURRENT_DATE`.

### 5.5 Input Validation (`FinancialValidator.kt`)
- `parseMonetaryInput`: enforces `NUMERIC(12,2)` range (`MAX_MONEY_AMOUNT = 9999999999.99`), maximum 2 decimal places, non-negative values, and rejects scientific notation.
- `parseUnitAreaInput`: enforces `NUMERIC(8,2)` range (`MAX_AREA_SQM = 999999.99`) and maximum 2 decimal places.
- Organization currency input (`OrganizationSetupScreen.kt`): validates 3 ASCII uppercase letters (`^[A-Z]{3}$`).

---

## 6. UI / UX

- **15 Screens:** `LoginScreen`, `OrganizationSetupScreen`, `DashboardScreen`, `PropertiesScreen`, `OwnersScreen`, `LeasesScreen`, `TenantsScreen`, `FinanceScreen`, `InstallmentsGlobalScreen`, `FinancialReportScreen`, `MaintenanceScreen`, `MoreScreen`, `NotificationsScreen`, `SettingsScreen`, `AuditLogsScreen`.
- **Dialogs:** `ForgotPasswordDialog`, `CreateOrganizationDialog`, `AddPropertyDialog`, `EditPropertyDialog`, `AddUnitDialog`, `EditUnitDialog`, `MaintenanceRequestDialog`, `AddOwnerDialog`, `EditOwnerDialog`, `CreateLeaseDialog`, `AddTenantDialog`, `EditTenantDialog`, `RecordPaymentDialog`, `RecordExpenseDialog`, `QuickPayInstallmentDialog`, `AddMaintenanceRequestDialog`, `VoidPaymentDialog`, `ConfirmActionDialog`, and `DatePickerDialog`.
- **10 Reusable Components (`ui/components/`):** `AppButtons`, `AppCards`, `AppTextFields`, `AppTopBar`, `ConfirmActionDialog`, `DatePickerDialog`, `DirectionUtils`, `EnumLabels`, `StateViews`, `StatusBadge`.
- **Theme & Typography:** Material 3 Light/Dark following system mode (`isSystemInDarkTheme()`), edge-to-edge layout enabled in `MainActivity`, semantic status colors via `LocalProEstateSemanticColors.current`.
- **BiDi / RTL & Accessibility:** `LocalLayoutDirection` flips between `en` (LTR) and `ar`/`fa` (RTL). `Icons.AutoMirrored.*` mirrors directional icons. Identifiers, dates, currencies, and percentages use Unicode `LRI`/`PDI` isolation (`ltrIsolate`) and Latin digits (`nu=latn`). `DashboardScreen` adapts its occupancy row into a `2x2` grid at `fontScale >= 1.3f`.

---

## 7. Data and Database

### 7.1 Schema Summary (`supabase/migrations/001`–`015`)
- **PostgreSQL extensions (2):** `pgcrypto`, `btree_gist` (requires **PostgreSQL 15+** for `security_invoker = true`).
- **Enums (14):** `org_role_enum`, `property_type_enum`, `unit_type_enum`, `unit_operational_status_enum`, `unit_occupancy_status_enum`, `lease_status_enum`, `payment_frequency_enum`, `installment_status_enum`, `payment_method_enum`, `payment_status_enum`, `maintenance_priority_enum`, `maintenance_status_enum`, `entity_type_enum`, `audit_action_enum`.
- **Tables (16 in `public`, all RLS-enabled):** `organizations`, `user_profiles`, `organization_memberships`, `owners`, `properties`, `units`, `tenants`, `leases`, `rent_installments`, `payments`, `payment_allocations`, `expenses`, `maintenance_requests`, `attachments`, `notifications`, `audit_logs`. Composite `(id, organization_id)` unique/foreign keys enforce tenant consistency.
- **View (1):** `public.units_with_occupancy` (`WITH (security_invoker = true)` in `009`; `GRANT SELECT TO authenticated`).
- **Indexes:** `14` explicit B-Tree indexes (`002`) + `1` GiST exclusion index (`004`).
- **Triggers (6 on 5 tables):** `trg_audit_leases`, `trg_audit_payments`, `trg_audit_expenses`, `trg_audit_maintenance` (`AFTER INSERT OR UPDATE` -> `process_audit_log()`), `trg_guard_lease_unit_availability`, `trg_guard_unit_maintenance`.
- **Storage bucket (`003`):** Private bucket `organization-files` (`public = false`).

### 7.2 SQL Functions & RPC Signatures

All 9 callable functions (2 helpers + 7 RPCs) use `SECURITY DEFINER`, `SET search_path = public, pg_temp`, revoke `PUBLIC`/`anon`, and grant `EXECUTE` to `authenticated`.

| Function | Parameters | Returns | Role Guard | Final Migration |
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

### 7.3 Role-Based RLS Matrix (`TO authenticated`; `anon` Denied)

`OA`=`ORG_ADMIN`, `PM`=`PROPERTY_MANAGER`, `ACC`=`ACCOUNTANT`, `MS`=`MAINTENANCE_STAFF`, `RO`=`READ_ONLY`.

| Table / Bucket | OA | PM | ACC | MS | RO | Notes |
|---|---|---|---|---|---|---|
| `organizations` | `S, I, U` | `S, I` | `S, I` | `S, I` | `S, I` | Organization membership-scoped reads |
| `user_profiles` | `S, I(self), U(self)` | `S, I(self), U(self)` | `S, I(self), U(self)` | `S, I(self), U(self)` | `S, I(self), U(self)` | Self-insert and self-update policies |
| `organization_memberships` | `S, I, U, D` | `S` | `S` | `S` | `S` | Admins manage memberships |
| `owners`, `properties`, `units`, `tenants`, `leases` | `S, I, U, D` | `S, I, U, D` | `S` | `S` | `S` | Portfolio and contract entities |
| `rent_installments`, `payments`, `payment_allocations` | `S` | `S` | `S` | `S` | `S` | Writes execute via RPCs |
| `expenses` | `S, I, U, D` | `S` | `S, I, U, D` | `S` | `S` | Operating expenses |
| `maintenance_requests` | `S, I, U, D` | `S, I, U, D` | `S` | `S, I, U, D` | `S` | Maintenance workflow |
| `attachments` | `S, I` | `S, I` | `S, I` | `S, I` | `S, I` | Organization-scoped metadata |
| `notifications` | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | `S, I, U, D` (own) | Scoped to `user_id = auth.uid()` |
| **`audit_logs`** | **`S`** | **—** | **—** | **—** | **`S`** | **Immutable; trigger-populated** |
| `storage.objects` (`organization-files`) | `S, I` | `S, I` | `S, I` | `S, I` | `S, I` | Private bucket scoped by org folder |

### 7.4 Local Storage (`PreferencesDataStore`)
Stores `active_org_id`, `active_org_name`, `active_org_role`, and `active_org_currency` in Jetpack DataStore (`proestate_prefs`).

---

## 8. Networking and Configuration

- **SDKs:** Supabase Kotlin BOM `3.0.2` (`auth-kt`, `postgrest-kt`), Ktor Android engine `3.0.1`, `kotlinx-serialization-json 1.7.3`.
- **Client configuration** ([SupabaseClientFactory.kt](../app/src/main/java/com/proestate/app/core/network/SupabaseClientFactory.kt)): `requestTimeout = 30.seconds`, `defaultLogLevel = LogLevel.WARNING` in debug builds and `LogLevel.NONE` in release builds.
- **Configuration injection:** [app/build.gradle.kts](../app/build.gradle.kts) reads `SUPABASE_URL` and `SUPABASE_ANON_KEY` from untracked `local.properties` into `BuildConfig`.
- **Error mapping:** [UiText.kt](../app/src/main/java/com/proestate/app/core/util/UiText.kt) maps SQL, PostgREST, Auth, and network errors to localized string resources.
- **Network & backup settings:** `usesCleartextTraffic="false"`, `allowBackup="false"`, and `fullBackupContent` / `dataExtractionRules` exclude all domains.

---

## 9. Build and Dependencies

| Setting / Library | Version / Value | Source |
|---|---|---|
| AGP | `9.5.3` | `gradle/libs.versions.toml` |
| Gradle Wrapper | `9.8.0` (`gradlew` LF) | `gradle/wrapper/gradle-wrapper.properties` |
| Kotlin / Plugins | `2.2.10` (`compose`, `serialization`) | `gradle/libs.versions.toml` |
| Daemon / CI JDK | **JDK `25`** | `gradle/gradle-daemon-jvm.properties`, `.github/workflows/android.yml` |
| Compilation Target | Java `17` / `JvmTarget.JVM_17` | `app/build.gradle.kts` |
| SDK Levels | `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35` | `app/build.gradle.kts` |
| Compose BOM | `2026.02.01` (`ui`, `graphics`, `material3`, `icons-extended`, debug `tooling`) | `gradle/libs.versions.toml` |
| AndroidX | `core-ktx 1.13.1`, `lifecycle-runtime-ktx 2.8.7`, `activity-compose 1.9.3`, `appcompat 1.7.0`, `datastore-preferences 1.1.1` | `gradle/libs.versions.toml` |
| Backend / Serialization | `supabase-bom 3.0.2` (`auth-kt`, `postgrest-kt`), `ktor-client-android 3.0.1`, `kotlinx-serialization-json 1.7.3` | `gradle/libs.versions.toml` |
| Tests | `junit 4.13.2`, `kotlinx-coroutines-test 1.10.1`, `androidx.test.ext:junit 1.2.1`, `espresso-core 3.6.1` | `gradle/libs.versions.toml` |
| CI Workflow | [android.yml](../.github/workflows/android.yml) (lint, unit tests, debug build, `gitleaks`, PR dependency review) | `.github/workflows/android.yml` |

---

## 10. Security Controls

- **Multi-tenant & RBAC Enforcement:** All 16 tables enable RLS `TO authenticated` (`anon` denied). `audit_logs` read access is restricted to `ORG_ADMIN` and `READ_ONLY` in both SQL RLS (`003_security_helper_functions_and_rls.sql`) and UI guards (`RolePermissions.kt`).
- **Secret Handling:** `local.properties` is ignored by Git. Only `SUPABASE_URL` and `SUPABASE_ANON_KEY` are supplied to client builds; `service_role` must never be placed in client code or configuration. `Logger.kt` restricts logging to `BuildConfig.DEBUG` and redacts JWTs, Bearer tokens, Supabase keys, key-value/JSON secrets, phone numbers, and email addresses.
- **Repository Hygiene:** `.gitignore` excludes `/local.properties`, `/.idea/`, `app/build/`, `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `*.hprof`, `google-services.json`, `supabase/.temp/`, and `.env*` (except `.env.example`).

---

## 11. Testing

- **Automated Unit Tests (`testDebugUnitTest`):** `22` suites, `207` tests, `0` failures, `0` errors, `0` skipped (freshly verified with JDK `25` in an isolated clone without `local.properties`). These are JVM unit tests with fake repositories and do not substitute for live end-to-end backend/device tests.
  - Core & utility: `I18nVerificationTest`, `LocalizationAndThemeConsistencyTest`, `LoggerRedactionTest`, `RolePermissionsTest`, `UiTextTest`
  - Data & domain: `DtoMappersTest`, `BackendDtoAndTimestampMappingTest`, `HighRiskContractRegressionTest`, `LeaseAndInstallmentModelTest`, `FinancialValidatorTest`
  - UI & ViewModels: `ViewModelStateAndPermissionsTest`, `ViewModelSubmissionAndMessageStateTest`, `ConcurrencyCancellationAndFormatterCacheTest`, `ViewModelTenantIsolationTest`, `AuthViewModelTest`, `OrganizationCurrencyInputTest`, `DashboardViewModelTest`, `FinanceViewModelTest`, `LeaseViewModelTest`, `MaintenanceViewModelTest`, `NotificationsViewModelTest`, `PropertyViewModelTest`
- **Lint (`lintDebug`):** `0` errors, `46` warnings, `0` hints (`ModifierParameter`: 24, `GradleDependency`: 9, `NewerVersionAvailable`: 6, `PluralsCandidate`: 3, `ObsoleteLintCustomCheck`: 1, `OldTargetApi`: 1, `UnusedAttribute`: 1, `AndroidGradlePluginVersion`: 1).
- **Instrumented Tests (`androidTest`):** Includes `ExampleInstrumentedTest.kt` (context smoke check only; not executed on a device during this documentation update).
- **SQL Verification Scripts (`supabase/tests/`):**
  - [maintenance_guard_verification.sql](../supabase/tests/maintenance_guard_verification.sql): verifies bidirectional unit maintenance and lease triggers inside a rolled-back transaction.
  - [rls_and_overlap_verification.sql](../supabase/tests/rls_and_overlap_verification.sql): database consistency and constraint check script (GiST overlap, unique/check constraints, and installment totals) inside a rolled-back transaction; note that despite its filename it does not execute multi-role RLS policy assertions.
- **More details:** See [testing-and-verification.md](testing-and-verification.md) for per-suite counts and the Verified vs. Unverified matrix.

---

## 12. Performance Characteristics

- **Caching:** `ThreadLocal`-cached `NumberFormat` (`CurrencyFormatter`) and `ConcurrentHashMap`-cached `DateTimeFormatter` (`DateFormatter`).
- **UI Rendering:** `LazyColumn` stable item keys and content types across list screens.
- **Concurrency:** Parallel `async` fetches in list repositories and cancellable read `Job` handles across feature ViewModels.

---

## 13. Development Environment

- **JDK:** OpenJDK `25` (matching `gradle/gradle-daemon-jvm.properties` `toolchainVersion=25` and CI).
- **Android SDK:** Platform `android-35` (compile/target) and Build Tools `35.0.0+`.
- **Line Endings & Wrapper:** `.gitattributes` enforces LF on `gradlew`, `*.sh`, `*.kt`, `*.kts`, `*.xml`, `*.sql`, `*.yml`, `*.md`, `*.properties` and CRLF on `gradlew.bat` / `*.bat`.

---

## 14. Installation and Setup

See [README.md](../README.md) for the quick-start overview and [setup-and-troubleshooting.md](setup-and-troubleshooting.md) for the complete runbook covering prerequisites, Supabase provisioning, applying migrations `001`–`015`, configuring `local.properties`, building and running the app, executing unit tests and lint, and resolving common errors.

---

## 15. Known Issues and Technical Limitations

### 15.1 Product & Operational Limitations
- **Online-only:** Requires an active internet connection and configured Supabase backend; no local cache or offline sync queue exists.
- **No push/scheduled notifications:** Notifications are generated synchronously when opening `NotificationsScreen` (no FCM or `WorkManager`).
- **No data export:** PDF and CSV exports are not implemented.
- **No attachments UI:** The `attachments` table and private `organization-files` Storage bucket exist in SQL only; `supabase-storage` is not installed in the client.
- **No member management UI:** Inviting users, assigning roles, and deactivating memberships are currently done through the Supabase Dashboard.
- **Release hardening pending:** `isMinifyEnabled = false` and no release signing config is defined in [app/build.gradle.kts](../app/build.gradle.kts).

### 15.2 Unverified Flows & Environments
- **Clean-room SQL replay:** Applying `supabase/migrations/001`–`015` sequentially to a brand-new empty PostgreSQL 15+ / Supabase database has **not** been executed in this repository audit.
- **Non-admin roles on device:** Historical live device testing covered `ORG_ADMIN` and cross-organization isolation only; `PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, and `READ_ONLY` are verified via JVM unit tests and static SQL inspection only.
- **Email sign-up & password reset E2E:** Implemented in code but not verified end-to-end against a live Supabase Auth project.
- **PR `dependency-review` CI job:** Defined in [android.yml](../.github/workflows/android.yml) for `pull_request` events; unverified until the first pull request runs.

### 15.3 Open Code & SQL Defects (Tracked for a Future Fix Task)
| Area | Location | Observed Defect |
|---|---|---|
| Expense currency | `FinanceRepositoryImpl.kt` | Omits `currency_code` on expense inserts, so PostgreSQL defaults every inserted expense to `'USD'`. |
| Audit trigger on `expenses` | `008_fix_audit_trigger_enum_comparison.sql` | `process_audit_log()` references `OLD.status` in the generic `ELSE` branch for `UPDATE`, but `expenses` has no `status` column. |
| Cancelled installment payment | `011_add_payment_date_to_rpc.sql` | `record_installment_payment()` does not reject installments whose status is `'CANCELLED'`. |
| Payment idempotency retries | `FinanceRepositoryImpl.kt` | Generates a fresh `UUID.randomUUID()` on every submission call rather than reusing one idempotency key per user attempt. |
| Lease termination DTO | `LeaseDtos.kt` | `TerminateLeaseResultDto.effectiveEndDate` is non-nullable `String` (risking deserialization failure if an RPC returns no date or `ALREADY_TERMINATED`). |
| Composite FK `ON DELETE SET NULL` | `002_core_tables_and_indexes.sql` | Composite foreign keys `(unit_id, organization_id)` on `expenses` and `(tenant_id, organization_id)` on `maintenance_requests` use `ON DELETE SET NULL`, which conflicts with `NOT NULL organization_id`. |
| Offline sign-out order | `AuthRepositoryImpl.kt` | `signOut()` calls `supabaseClient.auth.signOut()` before clearing `PreferencesDataStore`, leaving cached org/role intact if remote sign-out fails offline. |
| Blank `BuildConfig` crash | `SupabaseClientFactory.kt` | Missing `SUPABASE_URL` / `SUPABASE_ANON_KEY` throws an uncaught `IllegalArgumentException` on first lazy client access instead of rendering a configuration screen. |
| Midnight timezone skew | Client screens vs. `009`/`011` | Android uses device-local `LocalDate.now()` while PostgreSQL evaluates `CURRENT_DATE` in UTC, which can diverge by 1 day near midnight in `UTC+` timezones. |
| RLS / RPC gaps | `003`, `014`, `015` | `READ_ONLY` is permitted by `is_org_member` on `attachments_insert`, `storage_org_isolation_insert`, and `generate_due_notifications`; `notif_user` omits `is_org_member(organization_id)`; `org_insert` uses `WITH CHECK (true)`; `003` lacks `DROP POLICY IF EXISTS` (non-idempotent re-run); `leases`, `expenses`, and `maintenance_requests` retain broad direct-write policies. |

---

## 16. Future Roadmap (Planned)

*All items below are **Planned** and **not implemented**.*

1. **Bug-fix SQL migration (`016+`, requiring explicit review):** Fix `trg_audit_expenses` (`OLD.status` check), reject `CANCELLED` installments in `record_installment_payment()`, change composite FKs to `ON DELETE SET NULL (column)` syntax, tighten `READ_ONLY` access on `attachments`/`storage`/`generate_due_notifications`, add `is_org_member` to `notifications`, and add true multi-role RLS assertions in `supabase/tests/`.
2. **Client correctness fixes:** Pass organization `currency_code` on expense inserts, make `TerminateLeaseResultDto.effectiveEndDate` nullable, persist payment idempotency keys across retries, clear local session on offline `signOut()`, add a graceful missing-configuration screen for blank `BuildConfig`, and align UTC/local date validation.
3. **Decimal money & pagination:** Replace `Double` monetary serialization in DTOs with string-backed `BigDecimal`, and add server-side pagination/joins.
4. **Release hardening:** Enable `isMinifyEnabled = true`, configure environment-based release signing, tighten `app/proguard-rules.pro`, and test on API 26–34 devices.
5. **Product features:** In-app member management UI, attachments upload/viewer UI, offline caching, push/scheduled notifications, PDF/CSV exports, and optional Owner/Tenant portal views.
