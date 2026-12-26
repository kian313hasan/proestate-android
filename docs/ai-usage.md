# AI-Assisted Development & Attribution

This document provides a concise, factual disclosure of how AI tools were used in **ProEstate** and how their outputs were verified.

---

## 1. App Icon Provenance

- The application icon source file (`design/icon_source.png`) and the derived launcher mipmap PNGs (`app/src/main/res/mipmap-*/ic_launcher*.png`) were generated with **Google Gemini**.
- These assets are part of ProEstate's visual identity and are preserved unmodified.

---

## 2. Categories of AI Assistance

AI coding and writing assistants were used during development and maintenance for:

- **Architecture & code review:** Reviewing MVVM layering, repository error handling, Compose state management, and Supabase RLS/RPC alignment.
- **Testing & hygiene checks:** Expanding JVM unit test coverage, auditing secret hygiene, and checking localization parity across `en`, `ar`, and `fa`.
- **Documentation & presentation:** Structuring, editing, and cross-checking technical documentation, diagrams, and setup instructions against the actual codebase.

---

## 3. Human Review & Accountability

- No fabricated chat logs, generated screenshots, or unverified feature claims are included in this repository.
- All code, SQL, and documentation outputs were reviewed against the actual repository files, and build/test/lint metrics are verified directly from fresh Gradle XML reports and GitHub Actions CI runs.
- Copyright and project authorship follow the repository [LICENSE](../LICENSE) (MIT License — Copyright © 2026 `Eng0Hasan`).
