# RupeeRoot (`Rupeeeee`)

Personal finance web application in **INR (`₹`)** built with **Java 21**, **Spring Boot 3.4.3**, **PostgreSQL**, **Flyway**, and a responsive **Aqua Breeze** frontend powered by **Vanilla HTML/CSS/JS**, **Chart.js 4**, and **GSAP ScrollTrigger**.

> **Live Deployment**: [https://rupeeeee-production.up.railway.app](https://rupeeeee-production.up.railway.app)

---

## Table of Contents

- [Key Features](#key-features)
- [System Architecture](#system-architecture)
- [Core Workflows](#core-workflows)
- [Database Schema & Migrations](#database-schema--migrations)
- [Project Structure](#project-structure)
- [Local Setup & Running Tests](#local-setup--running-tests)
- [Cloud Deployment (Railway & Render + Neon)](#cloud-deployment-railway--render--neon)

---

## Key Features

- **Home Showcase (`index.html`)**: Interactive hero snapshot (`Monthly` / `Quarterly`), feature cards, integrated sign-in/register modal, working CSV export, and a side-by-side animated **How RupeeRoot works** showcase (**Wealth Card Stack** + **Expense Breakdown Donut**) powered by GSAP ScrollTrigger.
- **Session Authentication & Profile**: Cookie-based Spring Security session (`RUPEEROOT_SESSION`), `BCrypt` password hashing, CSRF protection, duplicate-email protection, password updates, one-click INR demo data seeding, and account deletion.
- **Unified Transactions Ledger**: Track `INCOME` and `EXPENSE` records with search, type/category/payment-method (`UPI`, `CASH`, `CARD`, `BANK_TRANSFER`, `WALLET`, `OTHER`) filters, date ranges, sorting, pagination, and RFC-4180 CSV export (`/api/transactions/export`).
- **Monthly Budgets & Alerts**: Per-category monthly limits with server-side `BigDecimal` spent, remaining, utilization percentage, and `WARNING` (`>= 80%`) / `EXCEEDED` (`> 100%`) indicators surfaced in the header Alert Bell.
- **Savings Goals (`GENERAL` & `EMERGENCY_FUND`)**: Target amounts, target dates, `ADD` / `SET` contribution tracking, automatic completion states, and dedicated `EMERGENCY_FUND` goal tagging.
- **Recurring Bills & Income**: Scheduled monthly bills and stipends with due-soon tracking and one-click logging into the main transaction ledger.
- **Split Expenses & IOUs**: Track friend balances (`OWED_TO_ME` / `I_OWE`) and settle splits cleanly into `transactions` with one click.
- **Analytics Dashboard**: Interactive Chart.js visualizations covering monthly income vs. expense comparisons, category breakdowns, weekly spending trends, and daily safe-to-spend metrics.
- **Financial Health Score Engine**: Pure `BigDecimal` weighted scoring engine evaluating **Savings Rate (30%)**, **Budget Adherence (25%)**, **Emergency Fund (25%)**, and **Debt Load (20%)** over up to 3 full calendar months, with automatic missing-data weight rescaling and prioritized actionable tips.

---

## System Architecture

```mermaid
flowchart LR
    subgraph Client["Frontend (Aqua Breeze UI)"]
        Pages["HTML Pages (Home, Dashboard, Ledger, Budgets, Goals, Splits, Analytics, Health Score)"]
        Comp["Reusable UI Modules (ui.js, shell.js, WealthCardStack, ExpenseDonutChart)"]
        Libs["Chart.js 4 & GSAP ScrollTrigger"]
        Pages --> Comp
        Pages --> Libs
    end

    subgraph Security["Spring Security Layer"]
        Filter["Session Auth + CSRF (RUPEEROOT_SESSION, BCrypt)"]
        Principal["Owner Isolation (@AuthenticationPrincipal)"]
        Filter --> Principal
    end

    subgraph Backend["Spring Boot 3.4.3 (Java 21)"]
        Ctrl["REST Controllers (11 Endpoint Groups)"]
        Svc["Service Interfaces & Impls (Server-side BigDecimal Math)"]
        Health["Financial Health Engine (4 Scorers + 4 TipRules)"]
        Err["GlobalExceptionHandler (Sanitized ApiError JSON)"]
        Ctrl --> Svc
        Svc --> Health
        Ctrl -.-> Err
    end

    subgraph Data["Persistence Layer"]
        Repo["Spring Data JPA (6 Repositories)"]
        Flyway["Flyway Migrations (V1 through V5)"]
        PG[("PostgreSQL 16+ (DECIMAL 15,2 Money)")]
        Repo --> PG
        Flyway --> PG
    end

    Client -->|"HTTPS / JSON + CSV"| Security
    Security --> Ctrl
    Svc --> Repo
```

### Architectural Principles
- **Strict Layering**: `Controller -> Service (interface + impl) -> Repository -> PostgreSQL`.
- **Financial Precision**: All balances, utilizations, percentages, and health scores are computed server-side with `BigDecimal` and stored as `DECIMAL(15,2)`.
- **Strict Tenant Isolation**: Every query filters by authenticated `userId` derived from `@AuthenticationPrincipal`; client-supplied owner identifiers are ignored.
- **Clean Error Contract**: Unhandled and validation errors pass through [`GlobalExceptionHandler`](src/main/java/com/rupeeroot/exception/GlobalExceptionHandler.java) and return [`ApiError`](src/main/java/com/rupeeroot/exception/ApiError.java) JSON without exposing internal stack traces.

---

## Core Workflows

### 1. Authentication & Request Lifecycle

```mermaid
sequenceDiagram
    actor User
    participant Browser as Browser UI (Home / App Shell)
    participant Sec as Spring Security (BCrypt + CSRF)
    participant API as REST Controller & Service
    participant DB as PostgreSQL

    User->>Browser: Submit Register / Login form
    Browser->>Sec: POST /api/auth/register or /api/auth/login
    Sec->>DB: Validate email & BCrypt password hash
    DB-->>Sec: Authenticated CustomUserDetails
    Sec-->>Browser: Set HttpOnly RUPEEROOT_SESSION cookie + XSRF-TOKEN
    User->>Browser: Open Dashboard / Transactions / Health Score
    Browser->>API: Authenticated API request + X-XSRF-TOKEN
    API->>Sec: Resolve current user (@AuthenticationPrincipal)
    API->>DB: Execute owner-scoped BigDecimal query
    DB-->>API: Scoped domain entities
    API-->>Browser: DTO JSON or RFC-4180 CSV response
```

### 2. Financial Health Score Pipeline

```mermaid
flowchart TD
    Req["GET /api/health-score"] --> Load["HealthInputsLoader (Aggregate up to 3 full months)"]
    Load --> CheckMonths{"Full months >= 1?"}
    CheckMonths -- No --> Insufficient["Return null score + warning (Keep component statuses)"]
    CheckMonths -- Yes --> Score4["Run 4 ComponentScorers"]

    Score4 --> C1["SavingsRateScorer (Weight 30%, Target 20%)"]
    Score4 --> C2["BudgetAdherenceScorer (Weight 25%, Penalty 200x)"]
    Score4 --> C3["EmergencyFundScorer (Weight 25%, Target 3 months)"]
    Score4 --> C4["DebtLoadScorer (Weight 20%)"]

    C1 & C2 & C3 & C4 --> CheckActive{"Active components >= 2?"}
    CheckActive -- No --> FewComp["Return null score + missing data warning"]
    CheckActive -- Yes --> Rescale["Rescale active weights to 100% (Exclude NO_DATA)"]
    Rescale --> Weighted["Compute weighted HALF_UP score 0-100 & Band"]
    Weighted --> Tips["Evaluate TipRules & prioritize tips"]
    Tips --> Resp["Return HealthScoreResponse JSON"]
```

### 3. Ledger Consolidation Workflows (Recurring & Splits)

```mermaid
flowchart LR
    Rec["Recurring Rule (PG Rent, SIP, Stipend)"] -->|"POST /api/recurring/{id}/log"| TxLedger[("transactions ledger (INCOME / EXPENSE)")]
    Split["Split / IOU (OWED_TO_ME / I_OWE)"] -->|"POST /api/splits/{id}/settle"| TxLedger
    CSV["Transactions Filter UI"] -->|"GET /api/transactions/export"| Download["Downloadable UTF-8 CSV"]
    TxLedger --> Analytics["Dashboard, Budgets & Financial Health Score"]
```

### 4. Continuous Deployment Workflow (GitHub to Railway)

```mermaid
flowchart LR
    Dev["Local Code & mvn package"] -->|"git push origin main"| GH["GitHub Repo (imsinghaditya07/Rupeeeee)"]
    GH -->|"Source Pull / Webhook"| RW["Railway Build (Dockerfile / Railpack Java 21)"]
    RW --> Post["RailwayEnvironmentPostProcessor (Auto prod + DATABASE_URL)"]
    Post --> DB["Railway Managed Postgres (Flyway V1-V5 migrations)"]
    Post --> HC["Health Check GET /api/health -> UP"]
```

---

## Database Schema & Migrations

Flyway runs automatically at startup (`src/main/resources/db/migration/`):
- **`V1__create_users_table.sql`**: `users` account credentials and financial targets.
- **`V2__create_transactions_table.sql`**: Unified `transactions` ledger (`INCOME` / `EXPENSE`, payment method, category).
- **`V3__create_budgets_and_goals_tables.sql`**: Monthly `budgets` and `savings_goals`.
- **`V4__create_recurring_and_splits_tables.sql`**: `recurring_transactions` and `split_expenses`.
- **`V5__add_goal_type_to_savings_goals.sql`**: Adds `goal_type` (`GENERAL` / `EMERGENCY_FUND`) for Health Score Emergency Fund tracking.

```mermaid
erDiagram
    USERS ||--o{ TRANSACTIONS : owns
    USERS ||--o{ BUDGETS : sets
    USERS ||--o{ SAVINGS_GOALS : tracks
    USERS ||--o{ RECURRING_TRANSACTIONS : schedules
    USERS ||--o{ SPLIT_EXPENSES : manages

    USERS {
        bigint id PK
        string email UK
        string full_name
        string password_hash
    }
    TRANSACTIONS {
        bigint id PK
        bigint user_id FK
        string type
        string category
        string payment_method
        decimal amount
        date transaction_date
    }
    BUDGETS {
        bigint id PK
        bigint user_id FK
        string category
        int month
        int year
        decimal limit_amount
    }
    SAVINGS_GOALS {
        bigint id PK
        bigint user_id FK
        string name
        string goal_type
        decimal target_amount
        decimal current_amount
        string status
    }
    RECURRING_TRANSACTIONS {
        bigint id PK
        bigint user_id FK
        string title
        string type
        decimal amount
        int day_of_month
    }
    SPLIT_EXPENSES {
        bigint id PK
        bigint user_id FK
        string friend_name
        string direction
        decimal amount
        boolean settled
    }
```

---

## Project Structure

```text
.
├── Dockerfile
├── railway.toml
├── pom.xml
├── docs/
│   └── PROGRESS.md
└── src
    ├── main
    │   ├── java/com/rupeeroot
    │   │   ├── RupeeRootApplication.java
    │   │   ├── config/                # SecurityConfig, CorsProperties, RailwayEnvironmentPostProcessor
    │   │   ├── controller/            # 11 REST controllers (/api/...)
    │   │   ├── dto/                   # Request/response records & aggregates
    │   │   ├── entity/                # JPA entities & enums
    │   │   ├── exception/             # ApiError & GlobalExceptionHandler
    │   │   ├── repository/            # 6 owner-scoped Spring Data repositories
    │   │   ├── security/              # CustomUserDetails & AuthEntryPoint
    │   │   └── service/
    │   │       ├── health/            # HealthScoreCalculator, Config, Scorers, TipRules
    │   │       └── impl/              # Business logic implementations
    │   └── resources
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       ├── db/migration/          # Flyway V1__ ... V5__ SQL scripts
    │       └── static/
    │           ├── *.html             # Home, Dashboard, Transactions, Budgets, Goals,
    │           │                      # Recurring, Splits, Analytics, Health Score, Profile, Auth
    │           ├── css/               # tokens.css, components.css, how-it-works.css
    │           └── js/
    │               ├── ui.js, shell.js, *.js
    │               └── components/how-it-works/
    │                   ├── formatters.js
    │                   ├── WealthCardStack.js
    │                   ├── ExpenseDonutChart.js
    │                   └── HowItWorksSection.js
    └── test/java/com/rupeeroot        # Integration & unit tests (H2 PostgreSQL mode)
```

---

## Local Setup & Running Tests

### Prerequisites
- **Java 21** (OpenJDK 21)
- **Maven 3.9+**
- **PostgreSQL 16+**

### Steps

1. **Create the local PostgreSQL database**:
   ```bash
   createdb rupeeroot
   ```

2. **Configure environment variables** (see [`.env.example`](.env.example)):
   ```bash
   export DB_HOST=localhost
   export DB_PORT=5432
   export DB_NAME=rupeeroot
   export DB_USERNAME=postgres
   export DB_PASSWORD=your_password
   ```

3. **Run the full test suite** (executes Flyway migrations + H2 in PostgreSQL compatibility mode):
   ```bash
   mvn test
   ```

4. **Build and run locally**:
   ```bash
   mvn spring-boot:run
   ```
   Open **[http://localhost:8080](http://localhost:8080)**.

---

## Cloud Deployment (Railway & Render + Neon)

### Option A: Railway (`railway.toml` + `Dockerfile`)
1. Push your branch to GitHub (`git push origin main`).
2. In Railway: **New Project -> Deploy from GitHub repo** -> select `Rupeeeee`.
3. Provision a **PostgreSQL** database in the same project (`+ Create -> Database -> Add PostgreSQL`).
4. In the web service **Variables**, link PostgreSQL:
   - `DATABASE_URL=${{Postgres.DATABASE_URL}}` *(or `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGPASSWORD`)*.
5. [`RailwayEnvironmentPostProcessor`](src/main/java/com/rupeeroot/config/RailwayEnvironmentPostProcessor.java) automatically enables `prod`, converts `postgresql://...` into JDBC credentials, trusts `RAILWAY_PUBLIC_DOMAIN` for CORS, and sets `Secure` cookies behind Railway's reverse proxy.
6. Railway builds the multi-stage Maven/Java 21 image from [`Dockerfile`](Dockerfile) and health-checks `/api/health` per [`railway.toml`](railway.toml).

### Option B: Render + Neon (Free Tier)
- **Web Service**: Deploy [`Dockerfile`](Dockerfile) on Render Free Tier with `SPRING_PROFILES_ACTIVE=prod`, `COOKIE_SECURE=true`, and `APP_CORS_ALLOWED_ORIGINS=https://your-app.onrender.com`.
- **Database**: Connect a **Neon Free Tier PostgreSQL** database via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
