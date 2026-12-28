<div align="center">

<img src="design/icon_source.png" width="110" alt="ProEstate app icon" />

# ProEstate

**Smart Real Estate Management System — University Graduation Project**

A multi-tenant native Android property management application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Supabase** (PostgreSQL, Auth, and PostgREST RPCs).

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
- [Screenshots](#screenshots)
- [Key Features](#key-features)
- [User Roles & Permissions](#user-roles--permissions)
- [Technology Stack](#technology-stack)
- [Architecture & Repository Structure](#architecture--repository-structure)
- [Installation & Setup](#installation--setup)
- [Testing & CI](#testing--ci)
- [Known Limitations](#known-limitations)
- [Documentation](#documentation)
- [AI Usage](#ai-usage)
- [Contributing](#contributing)
- [License](#license)

---

## Overview

**ProEstate** is a university graduation project and open-source Android portfolio application designed to solve common real-estate portfolio management challenges—preventing double-booked leases, tracking rent installments and partial payments accurately, isolating multiple agencies securely, and supporting multilingual RTL workflows on mobile.

It pairs a modern native Android client (MVVM with Jetpack Compose and Material 3) with a **Supabase / PostgreSQL** backend enforcing Row-Level Security (RLS), composite tenant foreign keys, GiST lease non-overlap constraints, and atomic RPCs for financial operations. Running the app end-to-end requires an active internet connection and a configured Supabase project; debug builds, unit tests, and lint run locally without backend credentials.

---

## Screenshots

Genuine screenshots captured directly from ProEstate running on an Android phone using synthetic demo data (`E2E Main Org`).

### Core Portfolio & Dashboard

| Dashboard (Light) | Property & Units | Leases & Contracts |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard-en.png" width="215" alt="ProEstate Dashboard Light Mode" /> | <img src="docs/screenshots/units-en.png" width="215" alt="ProEstate Property and Units" /> | <img src="docs/screenshots/leases-en.png" width="215" alt="ProEstate Leases and Contracts" /> |

### Finance & Reporting

| Due Installments | Payment Receipts | Financial Report |
| :---: | :---: | :---: |
| <img src="docs/screenshots/installments-en.png" width="215" alt="ProEstate Due Installments" /> | <img src="docs/screenshots/payments-en.png" width="215" alt="ProEstate Payment Receipts" /> | <img src="docs/screenshots/financial-report-en.png" width="215" alt="ProEstate Financial Report" /> |

### Dark Theme & Arabic RTL Support

| Dashboard (Dark) | Dashboard (Arabic RTL) | Leases (Arabic RTL) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard-dark-en.png" width="215" alt="ProEstate Dashboard Dark Mode" /> | <img src="docs/screenshots/dashboard-ar-rtl.png" width="215" alt="ProEstate Arabic RTL Dashboard" /> | <img src="docs/screenshots/leases-ar-rtl.png" width="215" alt="ProEstate Arabic RTL Leases" /> |

See [docs/screenshots/README.md](docs/screenshots/README.md) for the full `11`-screenshot gallery (including **Tenants** and **More**) and notes on screens intentionally omitted to protect active session/privacy.

---

## Key Features

### Authentication & Multi-Tenancy
- Email/password sign-in, sign-out, sign-up, and password reset via Supabase Auth *(sign-up & password reset implemented in code; live device testing covered sign-in & org flows)*
- Multi-organization picker, switching, and atomic organization creation (`create_organization_with_admin`) with 3-letter currency code validation

### Portfolio & Properties
- Owners, properties (`BUILDING`, `VILLA`, `COMPOUND`, `COMMERCIAL_TOWER`, `WAREHOUSE`), and units CRUD
- Dynamic occupancy tracking (`units_with_occupancy`) and operational maintenance status toggles with bidirectional lease/maintenance guards

### Leases & Installments
- Tenants CRUD (standalone or inline during lease creation)
- Atomic lease creation (`create_and_activate_lease`) with automatic installment scheduling and early termination (`terminate_lease`)

### Finance & Maintenance
- Full and partial rent payments (`record_installment_payment`), overpayment prevention, and payment voiding with reason tracking (`void_payment`)
- Operating expenses recorded per property or unit
- Maintenance requests with priority levels, status transitions, and combined filters

### Analytics, Audit & Multilingual UX
- Executive dashboard and financial report summarizing occupancy, collected revenue, overdue installments, expenses, and NOI
- On-demand due installment and lease expiry notifications (`generate_due_notifications`)
- Immutable trigger-populated audit log restricted to `ORG_ADMIN` and `READ_ONLY`
- Trilingual interface (**English** LTR, **Arabic** RTL, **Persian** RTL) with `440` keys per locale, Latin digits (`nu=latn`), Unicode BiDi isolation, and Light/Dark themes

### Core Business Rules Enforced in Code & SQL
- **Tenant isolation:** All `16` public tables enable RLS (`TO authenticated`; `anon` denied) with composite `(id, organization_id)` foreign keys.
- **No double-booking:** GiST exclusion index on `[start_date, effective_end_date)` prevents overlapping active/reserved leases on the same unit.
- **Maintenance/lease guards:** Database triggers prevent leasing an `UNDER_MAINTENANCE` unit and placing an actively leased unit under maintenance.
- **RPC-only financial ledger:** Direct client writes to `rent_installments`, `payments`, and `payment_allocations` are revoked (`014`); mutations execute through `SECURITY DEFINER` RPCs.
- **Aligned access control:** UI guards in `RolePermissions.kt` mirror PostgreSQL RLS policies (`audit_logs` reads limited to `ORG_ADMIN` and `READ_ONLY`).

---

## User Roles & Permissions

| Role | Owners, Properties, Units & Tenants | Leases | Payments & Expenses | Maintenance | Financial Report & Notifications | Audit Logs |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| `ORG_ADMIN` | Full | Create / Terminate | Record / Void / Expense | Create / Update | Read | **Read** |
| `PROPERTY_MANAGER` | Full | Create / Terminate | Read | Create / Update | Read | — |
| `ACCOUNTANT` | Read | Read | Record / Void / Expense | Read | Read | — |
| `MAINTENANCE_STAFF` | Read | Read | Read | Create / Update | Read | — |
| `READ_ONLY` | Read | Read | Read | Read | Read | **Read** |

Additional members and non-admin roles are currently assigned through the **Supabase Dashboard**. All five roles are covered by JVM unit tests and SQL RLS policies; live device testing covered `ORG_ADMIN` and cross-organization isolation.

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

ProEstate uses a single-module (`:app`, `com.proestate.app`) four-layer **MVVM** architecture with manual constructor DI (`DefaultAppContainer`, `AppViewModelProvider.Factory`) and manual Compose state navigation inside `MainActivity.kt` (`15` screens, `8` ViewModels).

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(15 Screens · Material 3 · EN/AR/FA)"] --> VM["8 StateFlow ViewModels"]
    VM --> DOM["Domain Layer\n(Models · 7 Repo Interfaces · Validator)"]
    VM --> CORE["Core Utilities\n(RolePermissions · UiText · Formatters)"]
    DATA["Data Layer\n(7 RepoImpls · DTOs · Mappers · DataStore)"] --> DOM
    DATA --> SB["Supabase Backend\n(Auth · PostgREST · RPCs · PostgreSQL RLS)"]
    DATA --> DS["PreferencesDataStore\n(Active Org Session)"]
```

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
├── design/icon_source.png          # Original application icon source (preserved unmodified)
├── docs/                           # Modular EN engineering docs, genuine screenshots & AR manuals
└── supabase/
    ├── migrations/                 # Immutable SQL migrations 001–015
    └── tests/                      # 2 rolled-back SQL constraint & trigger verification scripts
```

See [docs/architecture.md](docs/architecture.md) and [docs/database-architecture.md](docs/database-architecture.md) for detailed diagrams, navigation flow, ERD, RPC signatures, and RLS policies.

---

## Installation & Setup

**Prerequisites:** Android Studio bundling **JBR 25** (or standalone **JDK 25**), **Android SDK Platform 35** (Build Tools `35.0.0+`), **Git**, and a **Supabase** project.

1. **Clone the repository:**
   ```bash
   git clone https://github.com/kian313hasan/proestate-android.git
   cd proestate-android
   ```
2. **Provision Supabase:** Create a project, run `supabase/migrations/001` through `015` in exact numeric order in the SQL Editor, enable Email Auth, and verify the private `organization-files` Storage bucket exists. *(Fresh empty-DB replay of `001`–`015` has not yet been re-executed in automated CI.)*
3. **Configure `local.properties`** (ignored by Git):
   ```powershell
   Copy-Item local.properties.example local.properties   # Linux/macOS: cp local.properties.example local.properties
   ```
   Set `sdk.dir`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` (never use the `service_role` key in client builds).
4. **Build and run:** Open in Android Studio and launch on an Android 8.0+ (API 26+) device/emulator, or run `./gradlew installDebug` (Windows: `.\gradlew.bat installDebug`).
5. **First account:** Register a user in the app and create an organization; the creator is automatically assigned `ORG_ADMIN`.

For full steps and troubleshooting, see [docs/setup-and-troubleshooting.md](docs/setup-and-troubleshooting.md).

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

- **JVM Unit Tests:** `22` suites, `207` passed, `0` failed, `0` errors, `0` skipped
- **Android Lint:** `0` errors, `46` warnings, `0` hints
- **GitHub Actions CI:** Runs `build-and-test`, full-history `gitleaks` `secret-scan`, and PR-only `dependency-review` *(PR job unverified until the first pull request)*

Automated JVM tests complement—rather than replace—live device testing against a configured Supabase backend. See [docs/testing-and-verification.md](docs/testing-and-verification.md).

---

## Known Limitations

- **Online-only:** Requires active connectivity and a Supabase backend (no offline cache or background sync).
- **Scoped MVP omissions:** No push/scheduled notifications, no PDF/CSV export, no attachments upload UI (`attachments` / `organization-files` exist in SQL only), and no in-app member management screen.
- **Release hardening pending:** `isMinifyEnabled = false` and no release signing config is included.
- **Verification boundaries:** Live device testing covered `ORG_ADMIN` and cross-org isolation; email sign-up/password reset E2E, the four non-admin roles on device, and fresh empty-DB migration replay remain unverified.
- **Tracked engineering caveats:** Known code and SQL defects are transparently documented for future work in [docs/PROJECT_FULL_REPORT.md](docs/PROJECT_FULL_REPORT.md#15-known-issues-and-technical-limitations) and [docs/database-architecture.md](docs/database-architecture.md#7-verification-status--known-sql-caveats).

---

## Documentation

| Document | Language | Description |
|---|:---:|---|
| [Documentation Hub](docs/README.md) | EN | Navigation guide across all project docs |
| [Architecture Guide](docs/architecture.md) | EN | 4-layer MVVM, DI, navigation map & Mermaid diagrams |
| [Database Architecture](docs/database-architecture.md) | EN | 16-table ERD, migrations `001`–`015`, RPCs, RLS matrix & caveats |
| [Setup & Troubleshooting](docs/setup-and-troubleshooting.md) | EN | Fresh-clone Android & Supabase setup and common fixes |
| [Testing & Verification](docs/testing-and-verification.md) | EN | Suite/lint breakdown, CI jobs & Verified vs. Unverified matrix |
| [Screenshots Gallery](docs/screenshots/README.md) | EN | All `11` genuine phone screenshots & capture notes |
| [AI Usage](docs/AI_USAGE.md) | EN | Disclosure of AI tools, workflow, exploratory device testing & human review |
| [Full Technical Reference](docs/PROJECT_FULL_REPORT.md) | EN | Consolidated 16-section engineering reference |
| [Architecture & Design](docs/02_Architecture_and_Design.md) | AR | Arabic architectural overview |
| [User & Setup Manual](docs/04_User_Manual.md) | AR | Arabic setup and usage guide |

---

## AI Usage

At the project supervisor's request, four AI models (**Claude Sonnet**, **Google Gemini (Neon)**, **ChatGPT**, and **NVIDIA Nemotron 3 Ultra**) were used under the project owner's direction across planning, implementation, original icon creation, exploratory device testing, and documentation.
After the AI tools completed their work, the project owner personally reviewed, checked, verified, and approved all outputs and takes responsibility for the final project.
AI outputs and testing have inherent limits and do not guarantee defect-free software; see [docs/AI_USAGE.md](docs/AI_USAGE.md) for the full disclosure and [Known Limitations](#known-limitations).

---

## Contributing

Contributions are welcome. Please review [CONTRIBUTING.md](CONTRIBUTING.md) for branching rules, Conventional Commits, JDK 25 checks, 3-locale string parity, and the immutable migration policy (`016+` for new schema changes).

---

## License

Licensed under the [MIT License](LICENSE) — Copyright © 2026 `Eng0Hasan`.
