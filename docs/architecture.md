# Software Architecture Guide

ProEstate is a single-module (`:app`, package `com.proestate.app`) native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Supabase** (Auth, PostgREST, PostgreSQL RLS & RPCs).

---

## 1. Layered MVVM Architecture

Production code (`81` Kotlin files under `app/src/main/java/com/proestate/app/`) is organized into four layers plus entry points:

| Layer / Package | Files | Responsibilities |
|---|---:|---|
| Entry points (`com.proestate.app`) | `2` | `ProEstateApplication.kt` (lazy container host) and `MainActivity.kt` (Compose UI shell, ViewModels, manual navigation) |
| `core/` | `11` | Manual DI (`AppContainer`, `AppViewModelProvider`), `SupabaseClientFactory`, `AppLanguage`, `LocaleManager`, `AppResult`, `CurrencyFormatter`, `DateFormatter`, `Logger`, `RolePermissions`, `UiText` |
| `domain/` | `15` | Immutable domain models, `7` repository interfaces, and `FinancialValidator` |
| `data/` | `15` | `PreferencesDataStore`, `6` `@Serializable` DTO files, `DtoMappers.kt`, and `7` repository implementations |
| `ui/` | `38` | Material 3 theme (`ui/theme/`), `ProEstateDestinations.kt`, `10` shared component files, `8` ViewModels, and `15` Compose screens |

```mermaid
flowchart TD
    subgraph Client["Android App (:app)"]
        UI["UI Layer\n15 Compose Screens · 10 Shared Components · Material 3 Theme"]
        VM["State Layer\n8 StateFlow ViewModels"]
        CORE["Core Layer\nAppContainer · RolePermissions · UiText · LocaleManager · Logger"]
        DOM["Domain Layer\nModels · 7 Repository Interfaces · FinancialValidator"]
        DATA["Data Layer\n7 RepositoryImpls · DTOs · DtoMappers · PreferencesDataStore"]
    end

    subgraph External["Backend & Local Storage"]
        SB["Supabase\nGoTrue Auth · PostgREST · SECURITY DEFINER RPCs · PostgreSQL RLS"]
        DS["Jetpack DataStore\n(proestate_prefs)"]
    end

    UI --> VM
    VM --> DOM
    VM --> CORE
    DATA --> DOM
    DATA --> SB
    DATA --> DS
```

---

## 2. Dependency Injection & State Management

- **Manual constructor DI:** `DefaultAppContainer` in [AppContainer.kt](../app/src/main/java/com/proestate/app/core/di/AppContainer.kt) instantiates `SupabaseClient`, `PreferencesDataStore`, and all `7` repository implementations via `by lazy`. `AppViewModelProvider.Factory` wires repositories into the `8` ViewModels without Hilt or Koin.
- **Unidirectional state:** Each ViewModel exposes an immutable `StateFlow<*UiState>` backed by `MutableStateFlow`, collected in Compose via `collectAsState()`.
- **Multi-tenant state isolation:** When a user signs out or switches organizations, `MainActivity.clearFeatureViewModels()` invokes `clearState()` on all `7` feature ViewModels, cancelling active read `Job` handles and resetting UI state so data from a previous organization cannot linger on screen.

---

## 3. Navigation Design

Navigation uses **manual Compose state** inside [MainActivity.kt](../app/src/main/java/com/proestate/app/MainActivity.kt) backed by route constants in [ProEstateDestinations.kt](../app/src/main/java/com/proestate/app/ui/navigation/ProEstateDestinations.kt) (no `navigation-compose` dependency).

```mermaid
flowchart TD
    START["App Launch"] --> INIT{"isInitializing?"}
    INIT -->|Yes| LOADING["LoadingView"]
    INIT -->|No| AUTH{"isLoggedIn?"}
    AUTH -->|No| LOGIN["LoginScreen\n(Sign In / Sign Up / Reset)"]
    AUTH -->|Yes| ORG{"activeOrganizationId?"}
    ORG -->|Null| ORG_SETUP["OrganizationSetupScreen"]
    ORG -->|Set| SHELL["MainAppShell\n(5 Bottom Tabs)"]

    SHELL --> T0["DashboardScreen"]
    SHELL --> T1["PropertiesScreen"]
    SHELL --> T2["LeasesScreen"]
    SHELL --> T3["FinanceScreen"]
    SHELL --> T4["MoreScreen"]

    T1 --> OWN["OwnersScreen"]
    T2 --> TEN["TenantsScreen"]
    T3 --> INST["InstallmentsGlobalScreen"]
    T4 --> OWN
    T4 --> TEN
    T4 --> MAINT["MaintenanceScreen"]
    T4 --> NOTIF["NotificationsScreen"]
    T4 --> FINREP["FinancialReportScreen"]
    T4 --> AUDIT["AuditLogsScreen\n(ORG_ADMIN & READ_ONLY only)"]
    T4 --> SET["SettingsScreen"]
```

### All 15 Screens

| Group | Route Constant | Screen Composable | ViewModel |
|---|---|---|---|
| Auth | `LOGIN_ROUTE` | `LoginScreen` | `AuthViewModel` |
| Auth | `ORGANIZATION_SETUP_ROUTE` | `OrganizationSetupScreen` | `AuthViewModel` |
| Tab 0 | `DASHBOARD_ROUTE` | `DashboardScreen` | `DashboardViewModel` |
| Tab 1 | `PROPERTIES_ROUTE` | `PropertiesScreen` | `PropertyViewModel` |
| Tab 2 | `LEASES_ROUTE` | `LeasesScreen` | `LeaseViewModel` |
| Tab 3 | `FINANCE_ROUTE` | `FinanceScreen` | `FinanceViewModel` |
| Tab 4 | `MORE_ROUTE` | `MoreScreen` | Role-gated menu |
| Sub-screen | `OWNERS_ROUTE` | `OwnersScreen` | `PropertyViewModel` |
| Sub-screen | `TENANTS_ROUTE` | `TenantsScreen` | `LeaseViewModel` |
| Sub-screen | `INSTALLMENTS_ROUTE` | `InstallmentsGlobalScreen` | `FinanceViewModel` |
| Sub-screen | `FINANCIAL_REPORT_ROUTE` | `FinancialReportScreen` | Reads `DashboardViewModel` |
| Sub-screen | `MAINTENANCE_ROUTE` | `MaintenanceScreen` | `MaintenanceViewModel` |
| Sub-screen | `NOTIFICATIONS_ROUTE` | `NotificationsScreen` | `NotificationsViewModel` |
| Sub-screen | `AUDIT_LOGS_ROUTE` | `AuditLogsScreen` | `SettingsViewModel` |
| Sub-screen | `SETTINGS_ROUTE` | `SettingsScreen` | `SettingsViewModel` + `AuthViewModel` |

`effectiveSubScreen` enforces `RolePermissions.canViewAuditLogs(userRole)` (`ORG_ADMIN` and `READ_ONLY` only) before rendering `AuditLogsScreen`. `BackHandler` pops open sub-screens, then selected detail views, then returns to tab `0`.

---

## 4. Data Flow & Concurrency

1. User interactions trigger ViewModel functions that validate inputs and launch coroutines.
2. ViewModels call `domain/repository/*` interfaces implemented in `data/repository/*Impl.kt`.
3. Repository implementations query Supabase via `auth-kt` or `postgrest-kt` (using parallel `async` fetches for list screens that combine related tables).
4. DTOs map to domain models in `DtoMappers.kt` and return `AppResult.Success` or `AppResult.Error`.
5. `UiText.kt` maps database, PostgREST, Auth, and network error codes to localized string resources without leaking raw internal messages.

---

## 5. Localization, RTL & Accessibility

- **Supported languages:** English (`en`, LTR), Arabic (`ar`, RTL), and Persian (`fa`, RTL), switched at runtime via `LocaleManager` and `AppCompatDelegate.setApplicationLocales()`.
- **Resource parity:** `440` string keys per locale across `values/`, `values-ar/`, and `values-fa/`, verified by `I18nVerificationTest`.
- **Digits & BiDi:** Formatted currencies, dates, percentages, and IDs enforce Latin digits (`nu=latn`) and Unicode `LRI`/`PDI` isolation (`ltrIsolate`) to prevent mixed-direction layout glitches in Arabic and Persian.
- **Theming & Layout:** Material 3 Light/Dark follows system settings with semantic colors (`LocalProEstateSemanticColors.current`). `DashboardScreen` switches its occupancy row to a `2×2` grid when `fontScale >= 1.3f`.

---

## 6. Architectural Trade-Offs

- **No offline persistence:** Keeps multi-tenant consistency simple via PostgreSQL RLS, but requires active connectivity.
- **Domain validation coupling:** `FinancialValidator.kt` imports Android `R` resource IDs via `UiText`, coupling validation messages to Android resources.
- **Floating-point DTO transport:** Monetary amounts travel through DTOs as `Double` before mapping to `BigDecimal`; migrating to string-backed decimal fields is planned.
- **Client-side permission helpers:** `RolePermissions.kt` only controls UI visibility; PostgreSQL RLS and RPC guards remain the authoritative security boundary.

For schema, RPC contracts, and RLS details, see [database-architecture.md](database-architecture.md). For known defects, see [PROJECT_FULL_REPORT.md](PROJECT_FULL_REPORT.md#15-known-issues-and-technical-limitations).
