# Contributing to ProEstate

Thank you for contributing to ProEstate. Please follow these guidelines to keep the codebase reproducible, secure, and consistent across all three supported languages.

---

## 1. Branching & Pull Requests

- Work on a dedicated feature, fix, or docs branch created from `main` (e.g., `feat/lease-filters`, `fix/date-format`, `docs/setup-guide`).
- Keep pull requests focused and small; avoid mixing formatting-only changes with logic edits.
- Never force-push shared branches or rewrite Git history without explicit maintainer approval.
- All PRs must pass the [Android CI workflow](.github/workflows/android.yml) (lint, unit tests, debug build, `gitleaks` secret scan, and dependency review).

---

## 2. Commit Style

Use concise Conventional Commit prefixes:

- `feat:` — new user-facing capability
- `fix:` — bug fix
- `refactor:` / `perf:` — internal restructure or performance improvement
- `chore:` — cleanup, build, or tooling updates
- `test:` — unit or instrumented tests
- `docs:` — documentation updates

Example: `feat(leases): add status filter to lease list`

---

## 3. Required Local Checks

Use **JDK 25** (matching `gradle/gradle-daemon-jvm.properties` and CI). Run these before opening a PR:

- **Windows PowerShell:**
  ```powershell
  $env:JAVA_HOME = "<path-to-jdk-25>"
  .\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
  ```
- **Linux / macOS:**
  ```bash
  JAVA_HOME="<path-to-jdk-25>" ./gradlew lintDebug testDebugUnitTest assembleDebug --console=plain
  ```

Do not disable, skip, or weaken unit tests or lint checks to obtain a green build. Report exact counts from:
- `app/build/test-results/testDebugUnitTest/TEST-*.xml`
- `app/build/reports/lint-results-debug.xml`

---

## 4. Architecture & Localization Rules

- Maintain layer boundaries inside `:app`: `core/`, `domain/`, `data/`, `ui/`.
- Keep manual constructor DI (`DefaultAppContainer`, `AppViewModelProvider.Factory`); do not introduce Hilt/Koin without approval.
- Keep `core/util/RolePermissions.kt` aligned with Supabase RLS policies (notably, `audit_logs` reads are restricted to `ORG_ADMIN` and `READ_ONLY` only).
- **3-locale string parity:** Every string key added, changed, or removed must stay identical across:
  - `app/src/main/res/values/` (English)
  - `app/src/main/res/values-ar/` (Arabic)
  - `app/src/main/res/values-fa/` (Persian)
- Run `I18nVerificationTest` (included in `testDebugUnitTest`) to verify parity and format specifiers.

---

## 5. Database & Migration Rule

- **Never edit applied migrations** (`supabase/migrations/001` through `015`).
- Every schema, RLS, trigger, or RPC change must be added as a **new numbered migration** (`016_description.sql`, `017_description.sql`, ...) after review/approval.
- **Never run SQL directly against a live production Supabase project** from local scripts or automated tests; test against an isolated disposable database or local Supabase stack.
- Update `docs/PROJECT_FULL_REPORT.md` when schema, RPC signatures, or role permissions change.

---

## 6. Secret Handling & Hygiene

- **Never commit** `local.properties`, `.env`, keystores (`*.jks`, `*.keystore`, `*.p12`), private keys (`*.pem`, `*.key`), `google-services.json`, or real credentials.
- **Never embed** the Supabase `service_role` key anywhere in the Android app or client configuration.
- Use placeholders in templates, tests, and documentation (never real emails, passwords, JWTs, project refs, or hardware ADB device serials).
- Use **relative Markdown links** in `README.md`, `CONTRIBUTING.md`, and `docs/` — never `file:///` URLs or machine-specific drive paths.
- Keep `/.idea/` untracked.
