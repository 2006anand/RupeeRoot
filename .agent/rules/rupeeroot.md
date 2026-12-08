# RupeeRoot: Project Rules

## Project
RupeeRoot (`Rupeeeee`) is a Java personal-finance web app (INR, tailored for students and young earners).
Flow: track money -> understand spending -> control expenses -> build savings.
This repository was initialized greenfield (`README.md` only); follow the phased plan in `docs/architecture.md` and `docs/PROGRESS.md`. Preserve existing working code as phases progress and change only what the current phase requires.

## Stack
- Backend: Java 21, Spring Boot, Spring MVC, Spring Data JPA, Spring Security, Bean Validation, Maven, Flyway.
- Frontend: Vanilla HTML/CSS/JS served from Spring Boot static resources, Chart.js for charts.
- DB: Local PostgreSQL for development (`DECIMAL(15,2)` for money); Neon Free Tier PostgreSQL for free cloud deployment.
- Free only: no paid APIs, hosting, or services. Never activate billing. Verify a provider's current free-tier terms before recommending it. No AI API dependency.

## Design System
- Primary theme: **Aqua Breeze** (`#F0FAFC` page background, `#FFFFFF` card surface, `#2F6470` primary text, `#3CC3DA` primary action buttons with `#2F6470` text).
- Keep the design tokens and component specs in `docs/design-spec.md`. Reuse CSS variables everywhere.
- No generic admin template, no emoji as icons (use clean inline SVG icons), no copied third-party branding.

## Architecture
- Layers: Controller -> Service (interface + impl) -> Repository -> DB. Separate entities, DTOs, security, config, exceptions.
- Money: `BigDecimal` only (DB: `DECIMAL(15,2)`). Never `float`/`double`. All financial math in Java services, never in frontend JS.
- Derive the current user from the Spring Security principal. NEVER trust a user ID sent by the client. Every query is scoped to the owner.
- Passwords: BCrypt. No plaintext. No secrets in code or frontend. Provide `.env.example` only.
- Central exception handler (`@RestControllerAdvice`), consistent JSON error shape, no stack traces to clients.
- Use real OOP where it fits (interfaces, enums, DTOs, streams). Do not force inheritance.
- Formulas:
  - Balance = total income - total expenses
  - Monthly savings = monthly income - monthly expenses
  - Budget remaining = budget - spent; utilization = spent / budget x 100 (guard zero budget)
  - Goal progress = current / target x 100

## Execution stability (strict)
1. One phase per conversation. Never start the next phase on your own. Stop and wait for user approval.
2. Work in small steps: max ~5 files changed per step. Inspect before editing.
3. Read targeted files only. Never dump the whole repo or large logs into context. Use grep/search, then read specific ranges.
4. One build/test command at a time. No parallel builds, no background servers left running, no repeated dependency installs.
5. Never retry a failed command more than twice. Read the actual error, diagnose, then fix.
6. Never delete source files or DB data, overwrite `.env`, or run destructive migrations without explicit approval.
7. Never claim success without verifying (build passes, test passes, page loads).
8. Keep terminal output short (use `tail`, `--quiet`, filters).
9. After each step, update `docs/PROGRESS.md` (done, files changed, next step). This is the recovery checkpoint.
10. If you hit a failure: stop, record the last successful step in `docs/PROGRESS.md`, list partially modified files, then continue only when stable.

## End-of-phase report (always use this format, keep it short)
- Completed
- Files modified
- Tests run and results
- Errors / risks
- Remaining tasks
- Suggested commit message
Then STOP and wait for approval.
