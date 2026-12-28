# AI Usage Disclosure

## Overview

ProEstate was developed as a university graduation project. At the request of the project supervisor, available AI models were explored and applied across planning, implementation, asset creation, exploratory device testing, and publication preparation so that their practical role can be discussed transparently during the project defense.

This document records the actual contribution of each AI tool honestly—neither claiming that the entire project was generated autonomously by AI nor minimizing the substantial work performed with AI assistance.

---

## AI Tools and Roles

Only the four AI tools listed below were used on this project:

| Tool / Model | Developer | Actual Use | Project Stage | Type of Contribution |
|---|---|---|---|---|
| **Claude Sonnet** | Anthropic | Understanding the project idea and requirements, shaping scope and the work plan, writing detailed prompts for Gemini; during publication, authoring phase prompts, reviewing agent reports, and inspecting the repository (secret-history review and reading database access rules). | Planning, development coordination & publication | Requirements framing, work planning, prompt authoring, report review, and security/RLS inspection |
| **Google Gemini (Neon, coding agent)** | Google | Carrying out development tasks from structured prompts; during publication, performing repository audits, limited code cleanup, build fixes, adding regression tests, CI changes, documentation, and publishing preparation. | Implementation & publication | Application development, audit, cleanup, build/test/CI updates, and documentation |
| **ChatGPT** | OpenAI | Helping write and refine prompts (including expressing project needs clearly to Claude) and creating the original application icon (`design/icon_source.png`, consistent with its embedded OpenAI/ChatGPT C2PA metadata). | Prompt drafting & visual asset creation | Prompt refinement and original app icon generation |
| **NVIDIA Nemotron 3 Ultra** | NVIDIA | (a) Analysing the project and preparing a structured testing protocol; (b) operating the installed app on a connected physical Android phone as a user across multiple usage scenarios based on that protocol. | Testing & verification | Test protocol design and AI-agent-driven exploratory testing on a physical device |

---

## Collaboration Workflow

The project owner directed every stage of work, choosing scope and approving outputs as work moved between tools:

```mermaid
flowchart TD
    OWNER["Project Owner (Direction, Decisions, Review & Approval)"]

    OWNER --> CHATGPT["ChatGPT (OpenAI) - Prompt Refinement & App Icon"]
    CHATGPT --> CLAUDE["Claude Sonnet (Anthropic) - Scope, Plan, Prompts & Reviews"]
    OWNER --> CLAUDE

    CLAUDE --> GEMINI["Google Gemini (Neon) - Implementation, Audit, Cleanup, Tests, CI & Docs"]
    GEMINI --> CLAUDE

    OWNER --> NEMOTRON["NVIDIA Nemotron 3 Ultra - Test Protocol & Physical-Device Exploration"]
    NEMOTRON --> OWNER

    GEMINI --> OWNER
    CLAUDE --> OWNER
```

1. **Planning & Prompting:** The project owner used ChatGPT to refine how requirements were expressed and worked with Claude Sonnet to clarify scope, build a work plan, and produce detailed implementation prompts.
2. **Implementation & Publication Support:** Google Gemini (Neon, coding agent) executed those tasks in the codebase and later supported repository audits, limited code cleanup, build fixes, regression tests, CI updates, documentation, and publication preparation while Claude Sonnet authored phase prompts, reviewed reports, and inspected repository history and database access rules.
3. **Exploratory Device Testing:** NVIDIA Nemotron 3 Ultra analysed the project to draft a structured testing protocol and then exercised the installed application on a physical Android phone connected to the laptop.
4. **Asset Creation:** The original application icon (`design/icon_source.png`) was created using ChatGPT / OpenAI, matching the C2PA metadata embedded in the file.

---

## Testing in Two Stages

Exploratory testing with NVIDIA Nemotron 3 Ultra was conducted in two distinct stages and is **separate from the repository's automated JVM unit tests**:

1. **Stage 1 — Protocol Design:** NVIDIA Nemotron 3 Ultra analysed the whole project and produced a structured testing protocol covering core flows, edge cases, role behavior, and multilingual layouts.
2. **Stage 2 — Physical-Device Exploratory Execution:** With a physical Android phone connected to the project owner's laptop, Nemotron operated the installed ProEstate application as a user would—exercising features across different usage scenarios following that protocol. This is **AI-agent-driven exploratory testing on a physical Android device**, not automated unit testing.

**Role Coverage Scope (Based on Existing Test Records):**
- Physical-device test records cover **`ORG_ADMIN`** and cross-organization isolation only.
- The remaining four roles (**`PROPERTY_MANAGER`**, **`ACCOUNTANT`**, **`MAINTENANCE_STAFF`**, and **`READ_ONLY`**) were **not** executed on a physical device (blocked by using a single admin account during device testing) and are covered only by automated JVM unit tests and static SQL RLS policy definitions.
- Email sign-up and password reset flows were likewise not verified end-to-end on a physical device.

For the automated JVM unit test suites, Android Lint results, CI checks, and full verification boundaries, see [testing-and-verification.md](testing-and-verification.md).

---

## Project Owner Role

The project owner's role throughout the project consisted of:

- Directing the work across all project stages
- Making architectural, functional, and scope decisions
- Approving changes before they were kept
- Taking responsibility for the final project result

---

## Human Review and Verification

After the AI tools completed their work, the project owner personally reviewed, checked, and verified all outputs and approved the results included in this repository. The project owner takes full responsibility for the final project.

Human review and approval confirm ownership and oversight, but **do not guarantee that the software is free of defects**.

---

## Limitations and Responsibility

- **AI output can be wrong or incomplete:** AI-generated code, tests, audits, and documentation can contain errors, subtle edge-case bugs, or outdated assumptions.
- **Verification has real limits:** AI-agent-driven exploratory testing on a single `ORG_ADMIN` account and automated JVM unit tests with fake repositories do not replace multi-role live testing or clean-room database replay.
- **Known limitations remain visible:** Unresolved client defects, SQL/RLS caveats, unverified flows (such as non-admin roles on device and fresh empty-database replay of migrations `001`–`015`), and MVP scope boundaries are documented openly in:
  - [Full Technical Reference — Known Issues and Technical Limitations](PROJECT_FULL_REPORT.md#15-known-issues-and-technical-limitations)
  - [Database Architecture — Verification Status & Known SQL Caveats](database-architecture.md#7-verification-status--known-sql-caveats)
  - [Testing & Verification](testing-and-verification.md)
