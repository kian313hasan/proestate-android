# ProEstate

Multi-tenant native Android property management application built with Kotlin, Jetpack Compose, Material 3, and Supabase (PostgreSQL, Auth, and PostgREST RPCs).

ProEstate helps property management teams organize isolated organizations with database-enforced Row-Level Security (RLS) across five roles: `ORG_ADMIN`, `PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, and `READ_ONLY`.

## Features

- Multi-organization management with role-based access control (`ORG_ADMIN`, `PROPERTY_MANAGER`, `ACCOUNTANT`, `MAINTENANCE_STAFF`, `READ_ONLY`)
- Email/password sign-in, sign-up, and password reset via Supabase Auth
- Owners, properties, and units CRUD with bidirectional maintenance and lease guards
- Tenants and leases with atomic creation, GiST non-overlap enforcement, installment scheduling, and early termination
- Full and partial rent payments, overpayment prevention, and payment voiding with reason tracking
- Operating expenses recorded per property or unit
- Maintenance requests with priority levels, status transitions, and combined filters
- On-demand due installment and lease expiry notifications
- Executive dashboard and financial report (occupancy, revenue, overdue, expenses, NOI)
- Immutable audit log restricted to `ORG_ADMIN` and `READ_ONLY`
- Trilingual interface (English, Arabic, Persian) with RTL/LTR switching, Latin digits (`nu=latn`), and light/dark themes

## Tech Stack

| Component | Version |
|---|---|
| Android Gradle Plugin | `9.5.3` |
| Gradle Wrapper | `9.8.0` |
| Kotlin | `2.2.10` (`compose`, `serialization`) |
| JDK | `25` (targets Java `17` / `JvmTarget.JVM_17`) |
| Android SDK | `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35` |
| Jetpack Compose BOM | `2026.02.01` |
| Supabase Kotlin BOM | `3.0.2` (`auth-kt`, `postgrest-kt`) |
| Ktor Android Client | `3.0.1` |
| `kotlinx-serialization-json` | `1.7.3` |
| DataStore Preferences | `1.1.1` |
| Testing | JUnit `4.13.2`, `kotlinx-coroutines-test 1.10.1`, AndroidX JUnit `1.2.1`, Espresso `3.6.1` |

## Setup Guide (From Zero)

### 1. Install Required Tools

- **Android Studio** with bundled **JBR 25** (or install **JDK 25** separately)
- **Android SDK Platform 35 (API 35)** and **Build Tools 35.0.0+** via SDK Manager
- **Git**

### 2. Clone and Open

```bash
git clone https://github.com/kian313hasan/proestate-android.git
cd proestate-android
```

Open the folder in Android Studio and wait for Gradle sync.

### 3. Create and Configure a Supabase Project

1. Create a free project at Supabase.
2. Open **SQL Editor** and run every file in `supabase/migrations/` in numeric order from `001` through `015`. Do not skip any file.
3. Open **Authentication -> Providers** and confirm **Email** is enabled.
   - For quick local testing, turn off **Confirm email** under **Authentication -> Sign In / Providers** (or configure SMTP if you keep confirmation enabled).
4. Open **Storage** and confirm migration `003` created the private bucket `organization-files` (`public = false`).

### 4. Configure `local.properties`

Copy the template file to `local.properties` in the project root (it is ignored by Git):

- Windows PowerShell:
  ```powershell
  Copy-Item local.properties.example local.properties
  ```
- Linux / macOS:
  ```bash
  cp local.properties.example local.properties
  ```

Fill in the values:

```properties
sdk.dir=<path-to-android-sdk>
SUPABASE_URL=https://<your-project-ref>.supabase.co
SUPABASE_ANON_KEY=<your-anon-or-publishable-key>
```

Find your Project URL and `anon` / publishable key in the Supabase Dashboard under **Project Settings -> API** (or **Data API / API Keys**).

**Security warning:** Never place the `service_role` key in `local.properties`, source code, or any client build.

### 5. Build, Run, and Create the First Account

In Android Studio, select an Android 8.0+ (API 26+) emulator or device and click **Run**. From the command line:

- Windows PowerShell:
  ```powershell
  $env:JAVA_HOME = "<path-to-jdk-25>"
  .\gradlew.bat installDebug
  ```
- Linux / macOS:
  ```bash
  JAVA_HOME="<path-to-jdk-25>" ./gradlew installDebug
  ```

Launch the app, register your first user account, and create your first organization. The creator is automatically assigned `ORG_ADMIN`.

### 6. Run Tests and Lint

Debug builds, unit tests, and lint also work without `local.properties` (set `ANDROID_HOME` when `sdk.dir` is absent):

- Windows PowerShell:
  ```powershell
  $env:JAVA_HOME = "<path-to-jdk-25>"
  $env:ANDROID_HOME = "<path-to-android-sdk>"
  .\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
  ```
- Linux / macOS:
  ```bash
  JAVA_HOME="<path-to-jdk-25>" ANDROID_HOME="<path-to-android-sdk>" ./gradlew assembleDebug testDebugUnitTest lintDebug --console=plain
  ```

Reports are written to `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/reports/lint-results-debug.xml`.

## Common Problems and Fixes

1. **`JAVA_HOME is not set` or wrong JDK version:** Set `JAVA_HOME` to a JDK `25` installation (such as Android Studio's bundled `jbr` directory) to match `gradle/gradle-daemon-jvm.properties`.
2. **App fails on startup because `SUPABASE_URL` or `SUPABASE_ANON_KEY` is blank:** Add both values to `local.properties` at the repository root and rebuild so `BuildConfig` regenerates.
3. **`SDK location not found`:** Set `sdk.dir` in `local.properties` (escaped backslashes on Windows) or export `ANDROID_HOME` in your shell.
4. **SQL errors when running Supabase migrations:** Apply `001` through `015` strictly in numeric order inside a fresh empty database.
5. **`./gradlew: Permission denied` on Linux or macOS:** Run `chmod +x gradlew` and re-run the command.

## Known Limitations

- Requires an active internet connection and a configured Supabase backend.
- Assigning additional team members or non-admin roles is performed in the Supabase Dashboard.
- Release builds require your own signing configuration.

## Documentation

- [Technical Reference (EN)](docs/PROJECT_FULL_REPORT.md)
- [Architecture and Design (AR)](docs/02_Architecture_and_Design.md)
- [User and Setup Manual (AR)](docs/04_User_Manual.md)
- [Contributing Guidelines](CONTRIBUTING.md)

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
