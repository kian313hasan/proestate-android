# Contributing to ProEstate

Thank you for contributing to ProEstate. Please follow these guidelines to keep the codebase reproducible, secure, and consistent across all three supported languages.

---

## 1. Branching & Pull Requests

- Work on a dedicated feature, fix, or docs branch created from `main` (e.g., `feat/lease-filters`, `fix/expense-currency`, `docs/setup-guide`).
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
  $env:ANDROID_HOME = "<path-to-android-sdk>"   # required if local.properties is absent
  .\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
  ```
- **Linux / macOS:**
  ```bash
  JAVA_HOME="<path-to-jdk-25>" ANDROID_HOME="<path-to-android-sdk>" ./gradlew lintDebug testDebugUnitTest assembleDebug --console=plain
  ```

Do not disable, skip, or weaken unit tests or lint checks to obtain a green build. Report exact counts from:
- `app/build/test-results/testDebugUnitTest/TEST-*.xml`
- `app/build/reports/lint-results-debug.xml`

---

## 4. Architecture & Localization Rules

- Maintain layer boundaries inside `:app`: `core/`, `domain/`, `data/`, `ui/`.
- Keep manual constructor DI (`DefaultAppContainer`, `AppViewModelProvider.Factory`); do not introduce Hilt/Koin without approval.
- Keep `core/util/RolePermissions.kt` aligned with Supabase RLS policies (notably, `audit_logs` reads are restricted to `ORG_ADMIN` and `READ_ONLY` only).
- **3-locale string parity:** Every string key added, changed, or removed must stay identical across (`440` keys per locale currently):
  - `app/src/main/res/values/` (English)
  - `app/src/main/res/values-ar/` (Arabic)
  - `app/src/main/res/values-fa/` (Persian)
- Run `I18nVerificationTest` (included in `testDebugUnitTest`) to verify parity and format specifiers.

---

## 5. Database & Migration Rule

- **Never edit applied migrations** (`supabase/migrations/001` through `015`).
- Every schema, RLS, trigger, or RPC change must be added as a **new numbered migration** (`016_description.sql`, `017_description.sql`, ...) after review/approval.
- **Never run SQL directly against a live production Supabase project** from local scripts or automated tests; test against an isolated disposable database or local Supabase stack.

---

## 6. Documentation Sync

When behavior, schema, permissions, or verification counts change, update the matching guide listed in [docs/README.md](docs/README.md):

- Schema, RLS, triggers, or RPC signatures -> [docs/database-architecture.md](docs/database-architecture.md) and [docs/PROJECT_FULL_REPORT.md](docs/PROJECT_FULL_REPORT.md)
- Layers, DI, or screen routes -> [docs/architecture.md](docs/architecture.md)
- Test suites, lint counts, or CI steps -> [docs/testing-and-verification.md](docs/testing-and-verification.md)
- Fresh-clone setup or troubleshooting steps -> [docs/setup-and-troubleshooting.md](docs/setup-and-troubleshooting.md)

---

## 7. Secret Handling & Hygiene

- **Never commit** `local.properties`, `.env`, keystores (`*.jks`, `*.keystore`, `*.p12`), private keys (`*.pem`, `*.key`), `google-services.json`, or real credentials.
- **Never embed** the Supabase `service_role` key anywhere in the Android app or client configuration.
- Use placeholders in templates, tests, and documentation (never real emails, passwords, JWTs, project refs, or hardware ADB device serials).
- Use **relative Markdown links** in `README.md`, `CONTRIBUTING.md`, and `docs/` — never `file:///` URLs or machine-specific drive paths.
- Keep `/.idea/` untracked.
- Preserve existing branding assets (`design/icon_source.png` and launcher mipmaps) unless explicitly approved.

---

## Pull Request Checklist

- [ ] Focused branch created from `main` with Conventional Commit messages
- [ ] `assembleDebug`, `testDebugUnitTest`, and `lintDebug` passed locally with JDK 25 (counts reported from XML)
- [ ] All 3 string locales (`values/`, `values-ar/`, `values-fa/`) stay at identical key parity
- [ ] Applied migrations `001`–`015` were not modified; new schema changes use `016+`
- [ ] Documentation updated in sync with any code, schema, or test changes
- [ ] No secrets, `local.properties`, machine paths, or `file:///` links included
