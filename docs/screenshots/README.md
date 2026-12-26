# ProEstate Screenshots Guide

No genuine device or emulator screenshots are currently committed to this repository. Rather than committing mockups or generated illustrations, this directory defines the recommended set of **real** screenshots to capture from ProEstate running against a configured test Supabase backend.

---

## Recommended Screenshots to Capture

| # | Suggested Filename | Screen | Language / Theme | What to Showcase |
|---:|---|---|---|---|
| `01` | `01-login-en-light.png` | `LoginScreen` | EN · Light | Branding, sign-in card, language switcher |
| `02` | `02-org-setup.png` | `OrganizationSetupScreen` | EN · Light | Organization picker and atomic org creation |
| `03` | `03-dashboard-en-light.png` | `DashboardScreen` | EN · Light | Occupancy KPIs, revenue/overdue/expenses/NOI, quick actions |
| `04` | `04-dashboard-en-dark.png` | `DashboardScreen` | EN · Dark | Material 3 dark theme contrast & semantic status colors |
| `05` | `05-dashboard-ar-rtl.png` | `DashboardScreen` | AR · Light (RTL) | Arabic RTL mirroring, Latin numerals (`nu=latn`), BiDi isolation |
| `06` | `06-properties-units.png` | `PropertiesScreen` | EN · Light | Properties and units with live occupancy/maintenance badges |
| `07` | `07-leases-installments.png` | `LeasesScreen` | EN · Light | Active lease detail view with generated installment schedule |
| `08` | `08-finance-payments.png` | `FinanceScreen` | EN · Light | Payments ledger, partial/paid status badges, expense recording |
| `09` | `09-financial-report.png` | `FinancialReportScreen` | EN · Light | Portfolio financial and occupancy summary |
| `10` | `10-maintenance-fa-rtl.png` | `MaintenanceScreen` | FA · Dark (RTL) | Persian RTL support, priority/status filters |

*(Optional bonus: `11-audit-logs.png` showing `AuditLogsScreen` signed in as `ORG_ADMIN`.)*

---

## Capture & Privacy Checklist

Before committing any screenshot:

- Use **synthetic demo data only** (no real tenant names, phone numbers, national IDs, or personal email addresses).
- Do not expose Supabase project URLs, tokens, or `local.properties` values in screenshots or error toasts.
- Keep a consistent portrait phone resolution and hide sensitive notifications from the Android status bar.
- Preserve `design/icon_source.png` and launcher mipmap icons unmodified.

---

## Ready-to-Use Gallery Snippet for `README.md`

Once the real PNGs are added to `docs/screenshots/`, replace the placeholder note in `README.md` with a compact table such as:

```markdown
| Login | Dashboard (Light) | Dashboard (Dark) | Arabic RTL |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01-login-en-light.png" width="190" alt="Login screen" /> | <img src="docs/screenshots/03-dashboard-en-light.png" width="190" alt="Dashboard light mode" /> | <img src="docs/screenshots/04-dashboard-en-dark.png" width="190" alt="Dashboard dark mode" /> | <img src="docs/screenshots/05-dashboard-ar-rtl.png" width="190" alt="Arabic RTL dashboard" /> |
```
