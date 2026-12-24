# 02 — المعمارية وتصميم النظام (Architecture & Design)

هذا المستند يوثّق البنية الفعلية لمشروع **ProEstate** على منصة Android وقاعدة بيانات Supabase.

---

## 1. النظرة المعمارية العامة

يتبع التطبيق معمارية **Clean Architecture مبسطة مع نمط MVVM** داخل وحدة Gradle واحدة (`:app`) تتواصل مع خلفية **Supabase** (PostgreSQL + GoTrue Auth + PostgREST + RPCs):

```mermaid
flowchart LR
    UI["UI Layer (Jetpack Compose + Material 3)"] --> VM["ViewModels (8 StateFlow ViewModels)"]
    VM --> DOM["Domain Layer (Models, Repo Interfaces)"]
    VM --> CORE["Core Utils (RolePermissions, UiText, Formatters)"]
    DATA["Data Layer (7 RepositoryImpls, DTOs, Mappers, DataStore)"] --> DOM
    DATA --> SB["Supabase (Auth + PostgREST + PostgreSQL RPCs & RLS)"]
    DATA --> DS["PreferencesDataStore (Active Org & Session Prefs)"]
```

---

## 2. هيكل الطبقات والملفات الفعلية (`app/src/main/java/com/proestate/app/`)

إجمالي ملفات الإنتاج: **81 ملف Kotlin** موزعة كالتالي:

### أ. طبقة النواة والتهيئة (`core/`)
- **حقن الاعتماديات اليدوي (`core/di/`):**
  - [AppContainer.kt](../app/src/main/java/com/proestate/app/core/di/AppContainer.kt): ينشئ `SupabaseClient` والمستودعات السبعة بشكل كسول (`lazy`).
  - [AppViewModelProvider.kt](../app/src/main/java/com/proestate/app/core/di/AppViewModelProvider.kt): مصنع ViewModel يبني الـ ViewModels الثمانية (`AuthViewModel`, `DashboardViewModel`, `PropertyViewModel`, `LeaseViewModel`, `FinanceViewModel`, `MaintenanceViewModel`, `NotificationsViewModel`, `SettingsViewModel`).
- **الشبكة (`core/network/`):**
  - [SupabaseClientFactory.kt](../app/src/main/java/com/proestate/app/core/network/SupabaseClientFactory.kt): يهيّئ `SupabaseClient` بقراءة `BuildConfig.SUPABASE_URL` و`BuildConfig.SUPABASE_ANON_KEY` مع `Auth` و`Postgrest`، ومهلة طلب `requestTimeout = 30.seconds`، ومستوى تسجيل `defaultLogLevel` مضبوطاً على `LogLevel.WARNING` في `debug` و`LogLevel.NONE` في `release`.
- **التوطين (`core/localization/`):**
  - [AppLanguage.kt](../app/src/main/java/com/proestate/app/core/localization/AppLanguage.kt) (`en`, `ar`, `fa` مع `direction: LayoutDirection`).
  - [LocaleManager.kt](../app/src/main/java/com/proestate/app/core/localization/LocaleManager.kt): يدير تبديل اللغة عبر `AppCompatDelegate.setApplicationLocales` ويُزامن `Locale.setDefault`.
- **الأدوات (`core/util/`):**
  - [AppResult.kt](../app/src/main/java/com/proestate/app/core/util/AppResult.kt)، [UiText.kt](../app/src/main/java/com/proestate/app/core/util/UiText.kt) (تحويل أخطاء الخادم إلى موارد مترجمة + `Logger.e` للأخطاء غير المصنفة)، [CurrencyFormatter.kt](../app/src/main/java/com/proestate/app/core/util/CurrencyFormatter.kt)، [DateFormatter.kt](../app/src/main/java/com/proestate/app/core/util/DateFormatter.kt)، [RolePermissions.kt](../app/src/main/java/com/proestate/app/core/util/RolePermissions.kt)، و[Logger.kt](../app/src/main/java/com/proestate/app/core/util/Logger.kt).

### ب. طبقة النطاق (`domain/`)
- **النماذج (`domain/model/`):** `Enums.kt`, `OrganizationModels.kt`, `PropertyModels.kt`, `LeaseModels.kt` (يشمل `Lease.uiStatus`), `FinanceModels.kt`, `OperationsModels.kt`, `DashboardSummary.kt`.
- **واجهات المستودعات (`domain/repository/`):** 7 واجهات (`AuthRepository`, `PreferencesRepository`, `DashboardRepository`, `PropertyRepository`, `LeaseRepository`, `FinanceRepository`, `OperationsRepository`).
- **التحقق (`domain/validation/`):** [FinancialValidator.kt](../app/src/main/java/com/proestate/app/domain/validation/FinancialValidator.kt) للتحقق من المدخلات المالية وتواريخ العقود ومساحات الوحدات.

### ج. طبقة البيانات (`data/`)
- **التخزين المحلي (`data/local/`):** [PreferencesDataStore.kt](../app/src/main/java/com/proestate/app/data/local/PreferencesDataStore.kt) لحفظ بيانات المؤسسة النشطة (`orgId`, `orgName`, `role`, `currency`).
- **DTOs وMappers (`data/remote/`):** 6 ملفات DTO مع `kotlinx.serialization` و[DtoMappers.kt](../app/src/main/java/com/proestate/app/data/remote/mapper/DtoMappers.kt).
- **المستودعات (`data/repository/`):** 7 تطبيقات (`*RepositoryImpl.kt`) تستدعي جداول PostgREST وViews وRPCs مع ربط البيانات بالتوازي عبر `coroutineScope { async { ... } }`.
- **آلية التنقل الفعلية:** يدير [MainActivity.kt](../app/src/main/java/com/proestate/app/MainActivity.kt) التدفق بالكامل باستخدام حالة Jetpack Compose:
  1. **شاشات ما قبل الدخول:** `LoginScreen` ← `OrganizationSetupScreen` ← `MainAppShell`.
  2. **شريط التنقل السفلي (`NavigationBar` من Material 3):** يستخدم قائمة `BOTTOM_NAV_ITEMS` من [ProEstateDestinations.kt](../app/src/main/java/com/proestate/app/ui/navigation/ProEstateDestinations.kt) بـ **5 تبويبات**:
     - `0`: الرئيسية ([DashboardScreen.kt](../app/src/main/java/com/proestate/app/ui/screens/dashboard/DashboardScreen.kt))
     - `1`: العقارات ([PropertiesScreen.kt](../app/src/main/java/com/proestate/app/ui/screens/properties/PropertiesScreen.kt))
     - `2`: العقود ([LeasesScreen.kt](../app/src/main/java/com/proestate/app/ui/screens/leases/LeasesScreen.kt))
     - `3`: المالية ([FinanceScreen.kt](../app/src/main/java/com/proestate/app/ui/screens/finance/FinanceScreen.kt))
     - `4`: المزيد ([MoreScreen.kt](../app/src/main/java/com/proestate/app/ui/screens/more/MoreScreen.kt))
  3. **الشاشات الفرعية (محفوظة بـ `rememberSaveable` عبر `activeSubScreen` و`previousSubScreen`):** `OwnersScreen`, `TenantsScreen`, `InstallmentsGlobalScreen`, `FinancialReportScreen`, `MaintenanceScreen`, `NotificationsScreen`, `AuditLogsScreen`, `SettingsScreen`. حفظها بـ `rememberSaveable` يضمن بقاء المستخدم على نفس الشاشة عند تغيير اللغة أو تدوير الشاشة.
  4. **مكونات مشتركة (`ui/components/`):** `AppTopBar`, `AppCards`, `AppButtons`, `AppTextFields`, `StatusBadge`, `StateViews`, `DatePickerDialog`, `ConfirmActionDialog`, `DirectionUtils`, `EnumLabels`.
  5. **نظام التصميم (`ui/theme/`):** [Color.kt](../app/src/main/java/com/proestate/app/ui/theme/Color.kt) و[Theme.kt](../app/src/main/java/com/proestate/app/ui/theme/Theme.kt) بأسطح صلبة عالية التباين للوضعين الفاتح والداكن وألوان دلالية (`LocalProEstateSemanticColors`: `success`, `warning`, `info`) مع ربط `LocalLayoutDirection` بـ `LocalConfiguration`.

---

## 3. تصميم قاعدة البيانات (Supabase / PostgreSQL — الترحيلات `001` إلى `015`)

### أ. الجداول الأساسية (16 جدولاً في `002_core_tables_and_indexes.sql`)
- **الهوية والتعدد:** `organizations`, `user_profiles`, `organization_memberships`
- **العقارات والأشخاص:** `owners`, `properties`, `units`, `tenants`
- **العقود والأقساط:** `leases`, `rent_installments`
- **المالية:** `payments` (يحفظ الرقم المرجعي للسند في `reference_number`), `payment_allocations`, `expenses`
- **العمليات والتدقيق:** `maintenance_requests`, `notifications`, `audit_logs`, `attachments`

```mermaid
erDiagram
    organizations ||--o{ organization_memberships : has
    organizations ||--o{ owners : owns
    organizations ||--o{ properties : manages
    owners ||--o{ properties : owns
    properties ||--o{ units : contains
    organizations ||--o{ tenants : registers
    units ||--o{ leases : leased_by
    tenants ||--o{ leases : signs
    leases ||--o{ rent_installments : generates
    rent_installments ||--o{ payment_allocations : allocated_to
    payments ||--o{ payment_allocations : splits
    properties ||--o{ expenses : incurs
    units ||--o{ maintenance_requests : logs
    tenants ||--o{ maintenance_requests : reports
```

### ب. العروض (Views) والدوال الذرية (RPCs) والمشغّلات (Triggers)
| العنصر في PostgreSQL | الترحيل | الدور الوظيفي والأمني |
|---|---|---|
| `units_with_occupancy` (View) | `004`, `009` | يحسب حالة إشغال كل وحدة (`VACANT`/`OCCUPIED`/`RESERVED_FUTURE`/`UNDER_MAINTENANCE`) مع `SECURITY INVOKER` لاحترام RLS. |
| `is_org_member` / `has_org_role` | `003` | دوال مساعدة لسياسات RLS تضمن عزل البيانات بين المؤسسات وفحص الأدوار. |
| `create_organization_with_admin` | `010` | ينشئ المؤسسة وعضوية `ORG_ADMIN` في معاملة واحدة ذرية لتفادي مشكلة أول مؤسسة مع RLS. |
| `create_and_activate_lease` | `006`, `015` | ينشئ العقد ويولّد الأقساط تلقائياً ويحترم قيد `EXCLUDE USING gist` لمنع التداخل (`[start_date, effective_end_date)`). |
| `terminate_lease` | `013` | ينهي العقد النشط، يضبط `effective_end_date`، ويلغي الأقساط المستقبلية غير المسددة. |
| `record_installment_payment` | `006`, `011`, `015` | يسجّل الدفعة ويحدّث رصيد القسط وحالته (`PAID`/`PARTIALLY_PAID`) مع منع الدفع الزائد (`OVERPAYMENT`). أسقط الترحيل `015` النسخة القديمة ذات الـ 6 معاملات لحل تعارض `PGRST203`. |
| `void_payment` | `006` | يبطل سند القبض مع سبب الإلغاء ويعكس المبلغ من القسط المرتبط. |
| `get_dashboard_summary(p_org_id)` | `006`, `012` | يعيد مؤشرات الإشغال والإيرادات والمصروفات وصافي الدخل والمتأخرات وطلبات الصيانة المفتوحة. |
| `generate_due_notifications(p_org_id)` | `005`, `015` | يولّد إشعارات استحقاق الأقساط (خلال 3 أيام) وانتهاء العقود (خلال 30 يوماً) بدون تكرار (`dedup_key`). |
| `guard_lease_unit_availability` / `guard_unit_maintenance_with_active_lease` | `007` | مشغّلات تمنع تأجير وحدة تحت الصيانة أو وضع وحدة مؤجرة في الصيانة. |
| `process_audit_log` | `005`, `008` | مشغّل يوثّق تلقائياً عمليات الإضافة والتعديل وتغيير الحالة والإبطال في `audit_logs` غير القابل للتعديل. |

---

## 4. المكدّس التقني والإصدارات الفعلية (`gradle/libs.versions.toml`)

- **Android Gradle Plugin:** `9.5.3` | **Kotlin:** `2.2.10` | **JVM Target:** `17` *(يستخدم كل من Gradle Daemon وفق [gradle-daemon-jvm.properties](../gradle/gradle-daemon-jvm.properties) ومسار CI وفق [.github/workflows/android.yml](../.github/workflows/android.yml) الإصدار JDK `25`)*
- **SDK:** `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`
- **Jetpack Compose BOM:** `2026.02.01` + Material 3 + Material Icons Extended *(مُدارة عبر Compose BOM)*
- **Supabase Kotlin SDK:** `3.0.2` (`auth-kt`, `postgrest-kt`) + Ktor `3.0.1` (`ktor-client-android`؛ وتُحل `ktor-client-core` تلقائياً كاعتمادية غير مباشرة)
- **التخزين المحلي:** `datastore-preferences 1.1.1`، `appcompat 1.7.0`
- **الاختبارات:** `JUnit 4.13.2`, `kotlinx-coroutines-test 1.10.1`, `androidx.test.ext:junit 1.2.1`, `Espresso 3.6.1`
