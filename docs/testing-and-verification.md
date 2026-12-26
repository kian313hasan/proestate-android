# Testing & Verification

This document records the exact freshly executed local verification results and distinguishes clearly between **automated JVM unit tests**, **static analysis**, **CI jobs**, **SQL scripts**, and **live end-to-end device testing**.

---

## 1. Latest Fresh Local Verification

Executed in the isolated clone **without** `local.properties` using **JDK `25`** and **Android SDK `35`**:

```powershell
$env:JAVA_HOME = "<path-to-jdk-25>"
$env:ANDROID_HOME = "<path-to-android-sdk>"
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```

| Check | Result | Source Artifact |
|---|---|---|
| Build (`assembleDebug`) | **`BUILD SUCCESSFUL`** (`54/54` tasks executed, `2m 16s`) | `app/build/outputs/apk/debug/app-debug.apk` (`24,454,193` bytes) |
| JVM Unit Tests (`testDebugUnitTest`) | **`22` suites, `207` passed, `0` failed, `0` errors, `0` skipped** | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| Android Lint (`lintDebug`) | **`0` errors, `46` warnings, `0` hints** | `app/build/reports/lint-results-debug.xml` |
| String Parity (`values`, `values-ar`, `values-fa`) | **`440` / `440` / `440` keys** (`0` missing/extra) | Verified via XML & `I18nVerificationTest` |

### Lint Warning Breakdown (`46` Total)
- `ModifierParameter`: `24`
- `GradleDependency`: `9`
- `NewerVersionAvailable`: `6`
- `PluralsCandidate`: `3`
- `ObsoleteLintCustomCheck`: `1`
- `OldTargetApi`: `1`
- `UnusedAttribute`: `1`
- `AndroidGradlePluginVersion`: `1`

---

## 2. Unit Test Suites (`22` Suites, `207` Tests)

Test doubles live in `app/src/test/java/com/proestate/app/test/FakeRepositories.kt`.

### Core & Utility (`5` Suites · `33` Tests)
| Suite | Tests | Scope |
|---|---:|---|
| `I18nVerificationTest` | `2` | Key parity across `en`/`ar`/`fa` and no hardcoded AR/FA UI strings |
| `LocalizationAndThemeConsistencyTest` | `10` | Locale/currency formatting, BiDi isolation, format specifier parity |
| `LoggerRedactionTest` | `6` | Redaction of JWTs, Bearer tokens, Supabase keys, phones, emails |
| `RolePermissionsTest` | `2` | Permission checks across all `5` roles and `null` |
| `UiTextTest` | `13` | Mapping of auth, PostgREST, RPC, and network errors to localized messages |

### Data & Domain (`5` Suites · `82` Tests)
| Suite | Tests | Scope |
|---|---:|---|
| `DtoMappersTest` | `19` | DTO-to-domain conversions, dates, null handling, numeric mapping |
| `BackendDtoAndTimestampMappingTest` | `4` | Timestamp and backend DTO mapping edge cases |
| `HighRiskContractRegressionTest` | `6` | Regression checks on high-risk repository/domain contracts |
| `LeaseAndInstallmentModelTest` | `3` | Lease and installment date/status edge cases |
| `FinancialValidatorTest` | `50` | Monetary, area, and contract input validation |

### UI & ViewModels (`12` Suites · `92` Tests)
| Suite | Tests | Scope |
|---|---:|---|
| `AuthViewModelTest` | `20` | Sign-in, sign-up, session state, org setup/switching |
| `OrganizationCurrencyInputTest` | `2` | 3-letter ASCII currency validation |
| `DashboardViewModelTest` | `3` | Dashboard KPI loading and state updates |
| `FinanceViewModelTest` | `16` | Payments, voiding, expenses, global installments, overdue filtering |
| `LeaseViewModelTest` | `10` | Lease creation, installment listing, filters, termination |
| `MaintenanceViewModelTest` | `9` | Maintenance requests, status transitions, filters |
| `NotificationsViewModelTest` | `5` | Notification loading and mark-as-read state |
| `PropertyViewModelTest` | `4` | Owners, properties, units, maintenance toggle |
| `ViewModelStateAndPermissionsTest` | `9` | Role gating and ViewModel state consistency |
| `ViewModelSubmissionAndMessageStateTest` | `3` | Form submission state and inline feedback messages |
| `ConcurrencyCancellationAndFormatterCacheTest` | `6` | Job cancellation safety and formatter cache correctness |
| `ViewModelTenantIsolationTest` | `5` | Clearing/isolating feature ViewModels across organization switches |

---

## 3. Instrumented & SQL Verification Scripts

- **Android Instrumented Test:** `app/src/androidTest/java/com/proestate/app/ExampleInstrumentedTest.kt` contains a single context smoke test (`useAppContext`). It was **not** executed on a device/emulator during this documentation update.
- **SQL Verification Scripts (`supabase/tests/`):**
  - [maintenance_guard_verification.sql](../supabase/tests/maintenance_guard_verification.sql): executes bidirectional maintenance/lease trigger tests (migration `007`) inside a rolled-back transaction.
  - [rls_and_overlap_verification.sql](../supabase/tests/rls_and_overlap_verification.sql): tests GiST overlap exclusion, adjacent-date leases, and installment/constraint checks inside a rolled-back transaction. *(Despite its filename, it does not assert multi-role RLS isolation across different authenticated users.)*
  - Neither SQL script was executed during this documentation update because no disposable PostgreSQL database was attached.

---

## 4. GitHub Actions CI

Defined in [.github/workflows/android.yml](../.github/workflows/android.yml) with SHA-pinned actions and `contents: read` permissions:

| Job | Trigger | What It Checks | Status |
|---|---|---|---|
| `build-and-test` | Push & PR (`main`) | Gradle wrapper validation, JDK `25`, `./gradlew lintDebug testDebugUnitTest assembleDebug --console=plain` | Verified green on `main` |
| `secret-scan` | Push & PR (`main`) | Full-history (`fetch-depth: 0`) `gitleaks/gitleaks-action@v3` scan | Verified green on `main` |
| `dependency-review` | PR only (`main`) | `actions/dependency-review-action` failing on `high` severity | **Not verified** (no PR opened yet) |

---

## 5. Verified vs. Unverified Matrix

| Area | Status | Notes |
|---|---|---|
| Debug build, JVM unit tests (`22`/`207`), Android Lint (`0` errors) | **Verified** | Freshly executed in isolated clone with JDK `25` and no `local.properties` |
| 3-locale string key parity (`440`×3) & BiDi/formatter logic | **Verified** | Automated via `I18nVerificationTest` & `LocalizationAndThemeConsistencyTest` |
| `ORG_ADMIN` login, core CRUD & cross-org isolation | **Historical Device Test** | Prior project testing covered `ORG_ADMIN` only; not re-run during this docs update |
| `PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, `READ_ONLY` live RLS | **Unverified E2E** | Covered in JVM unit tests and static SQL inspection only |
| Email sign-up & password reset flows | **Unverified E2E** | Implemented in code; not verified end-to-end against live Supabase Auth |
| Clean-room replay of `supabase/migrations/001`–`015` | **Unverified** | Empty PostgreSQL `15+` replay was not executed |
| PR `dependency-review` CI job | **Unverified** | Triggered only on pull requests |
| Release build shrinking (`isMinifyEnabled = true`) & signing | **Not Implemented** | Release build currently has `isMinifyEnabled = false` and no signing config |
| Offline mode, push notifications, export, attachments UI, member UI | **Not Implemented** | Listed in [PROJECT_FULL_REPORT.md](PROJECT_FULL_REPORT.md#16-future-roadmap-planned) |
