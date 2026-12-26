<div align="center">

<img src="design/icon_source.png" width="110" alt="ProEstate app icon" />

# ProEstate

**Smart Real Estate Management System**

Multi-tenant native Android property management application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Supabase** (PostgreSQL, Auth, and PostgREST RPCs).

[![Android CI](https://github.com/kian313hasan/proestate-android/actions/workflows/android.yml/badge.svg)](https://github.com/kian313hasan/proestate-android/actions/workflows/android.yml)
![Platform](https://img.shields.io/badge/Platform-Android%20API%2026%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Backend](https://img.shields.io/badge/Backend-Supabase%20%7C%20PostgreSQL%20RLS-3ECF8E?logo=supabase&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [User Roles](#user-roles)
- [Visual Overview & Screenshots](#visual-overview--screenshots)
- [Technology Stack](#technology-stack)
- [Architecture & Repository Structure](#architecture--repository-structure)
- [Setup & Quick Start](#setup--quick-start)
- [Testing & CI](#testing--ci)
- [Known Limitations](#known-limitations)
- [Documentation](#documentation)
- [AI-Assisted Development](#ai-assisted-development)
- [Contributing](#contributing)
- [License](#license)

---

## Overview

**ProEstate** is an academic software engineering and open-source portfolio project designed to help property management teams manage portfolios across isolated organizations (`organizations`). It pairs a native Android client with a PostgreSQL/Supabase backend enforcing Row-Level Security (RLS), composite tenant foreign keys, GiST lease non-overlap constraints, and atomic RPCs for financial and lease mutations.

The application requires an active internet connection and a configured Supabase project to run end-to-end. Debug builds, JVM unit tests, and Android Lint run locally without backend credentials.

---

## Key Features

Status legend: **Unit-tested** (covered by automated JVM tests), **Device-tested** (`ORG_ADMIN` & cross-org isolation only), **Unverified E2E** (implemented in code; not verified end-to-end against a live backend).

### Authentication & Multi-Tenancy
- Email/password sign-in and sign-out via Supabase Auth *(sign-in device-tested for `ORG_ADMIN`; offline sign-out caveat documented below)*
- Email sign-up and password reset dialogs *(implemented in code; **Unverified E2E**)*
- Multi-organization listing, switching, and atomic creation (`create_organization_with_admin`) with 3-letter currency code validation *(unit-tested & device-tested)*

### Portfolio & Properties
- Owners, properties (`BUILDING`, `VILLA`, `COMPOUND`, `COMMERCIAL_TOWER`, `WAREHOUSE`), and units CRUD *(unit-tested & device-tested)*
- Dynamic occupancy view (`units_with_occupancy`) and unit operational maintenance toggle with bidirectional lease/maintenance guards *(unit-tested & SQL trigger-defined)*

### Leases & Installments
- Tenants CRUD and inline tenant creation during lease creation *(unit-tested & device-tested)*
- Atomic lease activation (`create_and_activate_lease`) with automatic installment schedule generation and early termination (`terminate_lease`) *(unit-tested; known DTO/timezone caveats listed in [Technical Reference](docs/PROJECT_FULL_REPORT.md#15-known-issues-and-technical-limitations))*

### Finance & Maintenance
- Full and partial rent payments (`record_installment_payment`), overpayment prevention, and payment voiding with reason tracking (`void_payment`) *(unit-tested; RPC-only writes in migration `014`)*
- Operating expenses per property or unit *(unit-tested; known non-USD currency & audit-trigger defects documented below)*
- Maintenance requests with priority levels, status transitions, and combined filters *(unit-tested)*

### Analytics, Audit & Multilingual UX
- Executive dashboard and financial report (occupancy rate, collected revenue, overdue total, expenses, NOI) *(unit-tested)*
- On-demand due installment and lease expiry notifications (`generate_due_notifications`) *(unit-tested; no push/background jobs)*
- Immutable trigger-populated audit log restricted to `ORG_ADMIN` and `READ_ONLY` *(unit-tested; `READ_ONLY` **Unverified E2E** on device)*
- Trilingual interface (**English** LTR, **Arabic** RTL, **Persian** RTL) with `440` keys per locale, Latin digits (`nu=latn`), Unicode BiDi isolation, and Light/Dark themes *(parity verified by `I18nVerificationTest`)*

### Core Business Rules Enforced in Code & SQL
- **Tenant isolation:** All `16` public tables enable RLS (`TO authenticated`; `anon` denied) with composite `(id, organization_id)` foreign keys.
- **No double-booking:** GiST exclusion index on `[start_date, effective_end_date)` prevents overlapping active/reserved leases on the same unit.
- **Maintenance/lease guards:** Database triggers block activating a lease on an `UNDER_MAINTENANCE` unit and setting an actively leased unit to `UNDER_MAINTENANCE`.
- **RPC-only financial ledger:** Direct client writes to `rent_installments`, `payments`, and `payment_allocations` are revoked (`014`); mutations run through `SECURITY DEFINER` RPCs.
- **Role alignment:** UI guards in `RolePermissions.kt` mirror SQL RLS policies (`audit_logs` reads limited to `ORG_ADMIN` and `READ_ONLY`).

---

## User Roles

| Role | Owners, Properties, Units & Tenants | Leases | Payments & Expenses | Maintenance | Financial Report & Notifications | Audit Logs |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| `ORG_ADMIN` | Full | Create / Terminate | Record / Void / Expense | Create / Update | Read | **Read** |
| `PROPERTY_MANAGER` | Full | Create / Terminate | Read | Create / Update | Read | — |
| `ACCOUNTANT` | Read | Read | Record / Void / Expense | Read | Read | — |
| `MAINTENANCE_STAFF` | Read | Read | Read | Create / Update | Read | — |
| `READ_ONLY` | Read | Read | Read | Read | Read | **Read** |

- Additional team members and non-admin roles are currently assigned via the **Supabase Dashboard** (no in-app member management screen yet).
- **Verification note:** Historical live device testing covered `ORG_ADMIN` and cross-organization isolation only; the other four roles are verified via JVM unit tests and SQL policy inspection (**Unverified E2E** on device).

---

## Visual Overview & Screenshots

> **Screenshots status:** No genuine device screenshots are committed yet. Rather than using mockups or generated images, [docs/screenshots/README.md](docs/screenshots/README.md) lists the `10` recommended screens to capture from a real emulator or device.

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(15 Screens · Material 3 · EN/AR/FA)"] --> VM["8 StateFlow ViewModels"]
    VM --> DOM["Domain Layer\n(Models · 7 Repo Interfaces · Validator)"]
    VM --> CORE["Core Utilities\n(RolePermissions · UiText · Formatters)"]
    DATA["Data Layer\n(7 RepoImpls · DTOs · Mappers · DataStore)"] --> DOM
    DATA --> SB["Supabase Backend\n(Auth · PostgREST · RPCs · PostgreSQL RLS)"]
    DATA --> DS["PreferencesDataStore\n(Active Org Session)"]
```

---

## Technology Stack

| Layer | Technology & Version |
|---|---|
| Language & Build | Kotlin `2.2.10` (`compose`, `serialization`), AGP `9.5.3`, Gradle Wrapper `9.8.0` |
| JDK / SDK | JDK `25` (targets Java `17` / `JvmTarget.JVM_17`), `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35` |
| UI & Theming | Jetpack Compose BOM `2026.02.01`, Material 3, Material Icons Extended, RTL/LTR |
| Backend & Network | Supabase Kotlin BOM `3.0.2` (`auth-kt`, `postgrest-kt`), Ktor Android `3.0.1`, PostgreSQL 15+ |
| Data & Serialization | `kotlinx-serialization-json 1.7.3`, Jetpack DataStore Preferences `1.1.1` |
| Testing & CI | JUnit `4.13.2`, `kotlinx-coroutines-test 1.10.1`, AndroidX JUnit `1.2.1`, Espresso `3.6.1`, GitHub Actions (`gitleaks`, lint, unit tests, dependency review) |

---

## Architecture & Repository Structure

ProEstate uses a single-module (`:app`, `com.proestate.app`) four-layer **MVVM** architecture with manual constructor DI (`DefaultAppContainer`, `AppViewModelProvider.Factory`) and manual Compose state navigation inside `MainActivity.kt` using `ProEstateDestinations` (no Hilt/Koin, no `navigation-compose`).

```text
proestate-android/
├── .github/workflows/android.yml   # CI: lint, unit tests, debug APK, gitleaks, PR dependency review
├── app/src/
│   ├── main/java/com/proestate/app/
│   │   ├── core/                   # DI, Supabase client factory, localization, formatters, RolePermissions, Logger
│   │   ├── domain/                 # Models, 7 repository interfaces, FinancialValidator
│   │   ├── data/                   # PreferencesDataStore, DTOs, mappers, 7 repository implementations
│   │   └── ui/                     # Material 3 theme, destinations, shared components, 8 ViewModels, 15 screens
│   ├── main/res/                   # values/, values-ar/, values-fa/ (440 keys each), adaptive icon mipmaps
│   ├── test/                       # 22 JVM unit test suites + FakeRepositories.kt
│   └── androidTest/                # Instrumented context test (ExampleInstrumentedTest.kt)
├── design/icon_source.png          # Original Gemini-generated app icon source (preserved unmodified)
├── docs/                           # Modular EN engineering docs + AR architecture & user manuals
└── supabase/
    ├── migrations/                 # Immutable SQL migrations 001–015
    └── tests/                      # 2 rolled-back SQL constraint & trigger verification scripts
```

See [docs/architecture.md](docs/architecture.md) for layered diagrams and screen navigation, and [docs/database-architecture.md](docs/database-architecture.md) for the ERD, RPC contracts, and RLS matrix.

---

## Setup & Quick Start

**Prerequisites:** Android Studio bundling **JBR 25** (or standalone **JDK 25**), **Android SDK Platform 35** (Build Tools `35.0.0+`), **Git**, and a **Supabase** project (required to run against a backend).

1. **Clone the repository:**
   ```bash
   git clone https://github.com/kian313hasan/proestate-android.git
   cd proestate-android
   ```
2. **Provision Supabase:** Create a project, run `supabase/migrations/001` through `015` in exact numeric order in the SQL Editor, confirm Email Auth is enabled, and verify the private `organization-files` Storage bucket exists. *(Note: clean-room replay of `001`–`015` on an empty disposable PostgreSQL 15+ database has **not** yet been executed in this repository audit.)*
3. **Configure `local.properties`** (ignored by Git):
   ```powershell
   Copy-Item local.properties.example local.properties   # Linux/macOS: cp local.properties.example local.properties
   ```
   Set `sdk.dir`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` (never use the `service_role` key in client builds).
4. **Build and run:** Open in Android Studio and launch on an Android 8.0+ (API 26+) device/emulator, or run `./gradlew installDebug` (Windows: `.\gradlew.bat installDebug`).
5. **First account:** Register a user in the app and create an organization; the creator is assigned `ORG_ADMIN`.

For full prerequisites, verification checks, and troubleshooting, see [docs/setup-and-troubleshooting.md](docs/setup-and-troubleshooting.md).

---

## Testing & CI

Debug builds, unit tests, and lint run **without** `local.properties` (set `JAVA_HOME` to JDK 25 and `ANDROID_HOME` to your Android SDK when `sdk.dir` is absent):

```powershell
# Windows PowerShell
$env:JAVA_HOME = "<path-to-jdk-25>"
$env:ANDROID_HOME = "<path-to-android-sdk>"
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```

```bash
# Linux / macOS
JAVA_HOME="<path-to-jdk-25>" ANDROID_HOME="<path-to-android-sdk>" ./gradlew assembleDebug testDebugUnitTest lintDebug --console=plain
```

**Fresh local verification results** (JDK `25`, isolated clone without `local.properties`):
- **JVM Unit Tests:** `22` suites, `207` passed, `0` failed, `0` errors, `0` skipped (`app/build/test-results/testDebugUnitTest/TEST-*.xml`)
- **Android Lint:** `0` errors, `46` warnings, `0` hints (`app/build/reports/lint-results-debug.xml`)
- **Debug APK:** Built (`app/build/outputs/apk/debug/app-debug.apk`, `24,454,193` bytes)
- **GitHub Actions CI:** Runs `build-and-test`, full-history `gitleaks` `secret-scan`, and PR-only `dependency-review` *(PR job unverified until the first pull request)*.

Unit tests do **not** replace end-to-end device testing against a live Supabase backend. See [docs/testing-and-verification.md](docs/testing-and-verification.md) for the full suite breakdown and Verified vs. Unverified matrix.

---

## Known Limitations

- **Online-only:** No offline cache, local database, or background sync queue.
- **No push/scheduled jobs, export, or attachment/member UI:** Notifications run on demand; no PDF/CSV export; `attachments` / `organization-files` exist in SQL only (no upload UI); member invitations/roles are managed in Supabase Dashboard.
- **Release hardening pending:** `isMinifyEnabled = false` and no release signing configuration.
- **Unverified areas:** Email sign-up/password reset E2E, live device testing of the 4 non-admin roles, and clean-room replay of migrations `001`–`015` on an empty database.
- **Open code/SQL defects tracked for a future fix task:** Expense insert omits `currency_code` (defaults to `USD`); `process_audit_log()` references `OLD.status` on `expenses` updates; `record_installment_payment()` does not reject `CANCELLED` installments and generates a fresh idempotency UUID per call; composite FKs using `ON DELETE SET NULL` target `NOT NULL organization_id`; offline `signOut()` skips local session clear; blank `BuildConfig` throws on launch; UTC vs. local midnight date skew; `READ_ONLY` RLS gaps on `attachments`, `storage.objects`, and `generate_due_notifications`.

Full details and planned roadmap items are tracked in [docs/PROJECT_FULL_REPORT.md](docs/PROJECT_FULL_REPORT.md#15-known-issues-and-technical-limitations) and [docs/database-architecture.md](docs/database-architecture.md#7-verification-status--known-sql-caveats).

---

## Documentation

| Document | Language | Description |
|---|:---:|---|
| [Documentation Hub](docs/README.md) | EN | Navigation guide across all repository docs |
| [Architecture Guide](docs/architecture.md) | EN | 4-layer MVVM, DI, navigation map, RTL & Mermaid diagrams |
| [Database Architecture](docs/database-architecture.md) | EN | 16-table ERD, migrations `001`–`015`, RPC contracts, RLS matrix & caveats |
| [Setup & Troubleshooting](docs/setup-and-troubleshooting.md) | EN | Fresh-clone Android & Supabase runbook and common fixes |
| [Testing & Verification](docs/testing-and-verification.md) | EN | Exact test/lint counts, CI jobs, SQL scripts & verification matrix |
| [Screenshots Guide](docs/screenshots/README.md) | EN | Recommended real device screenshots to capture |
| [AI Usage & Attribution](docs/ai-usage.md) | EN | Transparent disclosure of AI assistance and icon provenance |
| [Full Technical Reference](docs/PROJECT_FULL_REPORT.md) | EN | Consolidated 16-section engineering reference |
| [Architecture & Design](docs/02_Architecture_and_Design.md) | AR | Arabic architectural overview |
| [User & Setup Manual](docs/04_User_Manual.md) | AR | Arabic setup and usage guide |

---

## AI-Assisted Development

ProEstate uses AI tools responsibly for engineering review, test support, documentation editing, and visual asset creation—including the existing app icon (`design/icon_source.png`), which was generated with **Google Gemini** and preserved unchanged. All code, tests, and documentation claims are reviewed and verified against the repository; see [docs/ai-usage.md](docs/ai-usage.md).

---

## Contributing

Contributions are welcome. Please review [CONTRIBUTING.md](CONTRIBUTING.md) for branching rules, Conventional Commits, JDK 25 verification commands, 3-locale string parity, and the immutable migration policy (`016+` for new schema changes).

---

## License

Licensed under the [MIT License](LICENSE) — Copyright © 2026 `Eng0Hasan`.
