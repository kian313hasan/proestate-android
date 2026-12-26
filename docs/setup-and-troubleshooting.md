# Setup & Troubleshooting Guide

Step-by-step instructions for setting up **ProEstate** from a fresh clone, provisioning Supabase, running local checks, and resolving common issues.

---

## 1. Prerequisites

- **JDK `25`** — or **Android Studio** bundling JBR `25` (required by `gradle/gradle-daemon-jvm.properties` and CI; bytecode still targets Java `17` / `JvmTarget.JVM_17`).
- **Android SDK Platform `35` (API 35)** and **Build Tools `35.0.0+`** installed via Android Studio SDK Manager.
- **Git**.
- **Supabase account** *(only needed to run the app against a live backend; debug builds, JVM unit tests, and Android Lint run without Supabase credentials)*.

---

## 2. Clone & Open the Project

```bash
git clone https://github.com/kian313hasan/proestate-android.git
cd proestate-android
```

Open the folder in Android Studio and let Gradle sync finish.

---

## 3. Provision a Supabase Backend

> **Verification disclosure:** Applying `001`–`015` sequentially on a completely empty disposable PostgreSQL 15+ / Supabase instance has **not** been executed in this repository's automated audit. Run against a fresh disposable/test Supabase project first—never run unreviewed SQL scripts against a production database.

1. Create a new project in Supabase (PostgreSQL `15+` is required for `security_invoker = true`).
2. Open the **SQL Editor** and run **every** file in [supabase/migrations/](../supabase/migrations/) in strict numeric order from `001` through `015` without skipping any file.
3. Open **Authentication -> Providers** and ensure **Email** is enabled.
   - For quick local testing, you can disable **Confirm email** under **Authentication -> Sign In / Providers** (or configure SMTP if you keep email confirmation enabled).
4. Verify the setup in Supabase Studio:
   - `16` tables exist under `public`, each with Row-Level Security enabled.
   - View `public.units_with_occupancy` exists with `security_invoker = true`.
   - Private Storage bucket `organization-files` exists (`public = false`).
   - All `7` callable RPCs exist without duplicate overloads (see [database-architecture.md](database-architecture.md#4-security-definer-functions--rpc-contracts)).

---

## 4. Configure `local.properties`

Copy [local.properties.example](../local.properties.example) to `local.properties` at the repository root (`local.properties` is ignored by Git):

```powershell
# Windows PowerShell
Copy-Item local.properties.example local.properties
```

```bash
# Linux / macOS
cp local.properties.example local.properties
```

Populate `local.properties` with your SDK path and public client configuration:

```properties
sdk.dir=<path-to-android-sdk>
SUPABASE_URL=https://<your-project-ref>.supabase.co
SUPABASE_ANON_KEY=<your-anon-or-publishable-key>
```

> **Security rule:** Never place the Supabase **`service_role`** key in `local.properties`, source code, or any client build. Never commit `local.properties`. On Windows, escape backslashes in `sdk.dir` (or use forward slashes).

---

## 5. Build, Install & Create the First Account

1. Select an **Android 8.0+ (API 26+)** emulator or physical device in Android Studio and click **Run**, or install from the CLI:
   ```powershell
   # Windows PowerShell
   $env:JAVA_HOME = "<path-to-jdk-25>"
   .\gradlew.bat installDebug
   ```
   ```bash
   # Linux / macOS
   JAVA_HOME="<path-to-jdk-25>" ./gradlew installDebug
   ```
2. Launch **ProEstate**, register your first account, and create an organization (`create_organization_with_admin` automatically assigns `ORG_ADMIN`).
3. To test additional roles (`PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, `READ_ONLY`), insert corresponding rows into `public.organization_memberships` in the Supabase Dashboard (no in-app member invitation UI exists yet).

---

## 6. Run Debug Build, Unit Tests & Lint (Without Credentials)

Credential-free verification runs cleanly without `local.properties`. Set `ANDROID_HOME` when `sdk.dir` is absent:

```powershell
# Windows PowerShell
$env:JAVA_HOME = "<path-to-jdk-25>"
$env:ANDROID_HOME = "<path-to-android-sdk>"
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```

```bash
# Linux / macOS
JAVA_HOME="<path-to-jdk-25>" ANDROID_HOME="<path-to-android-sdk>" ./gradlew lintDebug testDebugUnitTest assembleDebug --console=plain
```

Output locations:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Unit test XMLs: `app/build/test-results/testDebugUnitTest/TEST-*.xml`
- Unit test HTML: `app/build/reports/tests/testDebugUnitTest/index.html`
- Lint XML / HTML: `app/build/reports/lint-results-debug.xml` / `.html`

---

## 7. Troubleshooting

| Symptom | Cause | Resolution |
|---|---|---|
| `ERROR: JAVA_HOME is not set` or incompatible JDK version | Missing JDK `25` | Point `JAVA_HOME` to a JDK `25` install (such as Android Studio's bundled `jbr` directory) to match `gradle/gradle-daemon-jvm.properties`. |
| `SDK location not found` | Missing `sdk.dir` and `ANDROID_HOME` | Set `sdk.dir` in `local.properties` or export `ANDROID_HOME` in your shell before running Gradle. |
| App crashes on launch with `SUPABASE_URL not set` or `SUPABASE_ANON_KEY not set` | Blank `BuildConfig` fields (`local.properties` missing or incomplete) | Add both values to `local.properties` and rebuild so `BuildConfig` regenerates. |
| SQL errors when applying migrations | Wrong execution order or re-running `003` | Apply `001`–`015` strictly in numeric order on a fresh empty database. Do not re-run `003` on an already-initialized DB (`003` lacks `DROP POLICY IF EXISTS`). |
| `./gradlew: Permission denied` on Linux/macOS | Execute bit cleared locally | Run `chmod +x gradlew` and re-run the command. |
| Same-day lease displays `RESERVED_FUTURE` or payment date rejected near midnight | Device-local `LocalDate.now()` vs. PostgreSQL UTC `CURRENT_DATE` | Expected known skew in `UTC+` timezones between local midnight and UTC midnight. |
| Expenses inserted for non-USD org display `'USD'` | Known defect in `FinanceRepositoryImpl` | Expense inserts currently omit `currency_code`, falling back to column default `'USD'` (tracked for a future fix). |
| Updating an expense fails in PostgreSQL | Known defect in migration `008` | `process_audit_log()` references `OLD.status` on `UPDATE`, and `expenses` has no `status` column (tracked for migration `016+`). |
