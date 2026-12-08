# RupeeRoot Architecture Specification

## 1. System Overview
RupeeRoot is a monolithic Spring Boot 3 (Java 21) web application serving a REST API (`/api/**`) and static HTML/CSS/JS + Chart.js frontend (`src/main/resources/static/`), backed by PostgreSQL with Flyway migrations.

- **Money Representation**: `java.math.BigDecimal` in Java, `DECIMAL(15,2)` in PostgreSQL, serialized cleanly in JSON DTOs. All totals, remaining amounts, utilization percentages, and savings rates are computed on the server.
- **Ownership & Security**: Every authenticated query derives `userId` from the Spring Security `Principal` / `@AuthenticationPrincipal`—client-supplied owner IDs are never accepted.

---

## 2. Package Layout (`com.rupeeroot`)
```text
src/main/java/com/rupeeroot/
├── RupeeRootApplication.java
├── config/
│   ├── SecurityConfig.java          # Session auth, BCrypt, CORS, CSRF, public vs protected routes
│   ├── CorsProperties.java          # Typed allowed-origins configuration
│   └── WebConfig.java
├── security/
│   ├── CustomUserDetails.java       # Holds authenticated userId + email
│   ├── CustomUserDetailsService.java
│   └── AuthEntryPoint.java          # Returns 401 JSON for unauthenticated /api/** calls
├── exception/
│   ├── GlobalExceptionHandler.java  # @RestControllerAdvice
│   ├── ApiError.java                # Standard JSON error payload
│   ├── ResourceNotFoundException.java
│   ├── DuplicateResourceException.java
│   └── BadRequestException.java
├── entity/
│   ├── User.java
│   ├── Transaction.java
│   ├── TransactionType.java         # Enum: INCOME, EXPENSE
│   ├── PaymentMethod.java           # Enum: UPI, CASH, CARD, BANK_TRANSFER, WALLET, OTHER
│   ├── Budget.java
│   ├── SavingsGoal.java
│   └── GoalStatus.java              # Enum: ACTIVE, COMPLETED, PAUSED
├── dto/
│   ├── auth/        (RegisterRequest, LoginRequest, AuthResponse, UpdateProfileRequest, ChangePasswordRequest, UserProfileDto)
│   ├── transaction/ (TransactionRequest, TransactionResponse, TransactionSummaryDto)
│   ├── budget/      (BudgetRequest, BudgetResponse)
│   ├── goal/        (GoalRequest, GoalResponse, GoalProgressRequest)
│   └── analytics/   (AnalyticsSummaryDto, MonthlyPointDto, CategoryBreakdownDto, WeeklySpendDto)
├── repository/
│   ├── UserRepository.java
│   ├── TransactionRepository.java   # JPA Specifications + JPQL aggregate queries
│   ├── BudgetRepository.java
│   └── SavingsGoalRepository.java
├── service/
│   ├── AuthService.java / impl/AuthServiceImpl.java
│   ├── TransactionService.java / impl/TransactionServiceImpl.java
│   ├── BudgetService.java / impl/BudgetServiceImpl.java
│   ├── SavingsGoalService.java / impl/SavingsGoalServiceImpl.java
│   └── AnalyticsService.java / impl/AnalyticsServiceImpl.java
└── controller/
    ├── AuthController.java
    ├── ProfileController.java
    ├── TransactionController.java   # /api/transactions + thin /api/income, /api/expenses views
    ├── BudgetController.java
    ├── SavingsGoalController.java
    └── AnalyticsController.java
```

---

## 3. Domain Entities & Database Schema (Flyway)

### `users` (`V1__create_users_table.sql`)
| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `BIGSERIAL` | PK |
| `full_name` | `VARCHAR(100)` | NOT NULL |
| `email` | `VARCHAR(150)` | NOT NULL, UNIQUE (stored lowercase) |
| `password_hash` | `VARCHAR(255)` | NOT NULL (BCrypt) |
| `monthly_allowance_goal` | `DECIMAL(15,2)` | Optional target/profile preference |
| `created_at` | `TIMESTAMPTZ` | NOT NULL, DEFAULT NOW() |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL |

### `transactions` (`V2__create_transactions_table.sql`)
| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `BIGSERIAL` | PK |
| `user_id` | `BIGINT` | FK -> `users(id)` ON DELETE CASCADE, indexed |
| `type` | `VARCHAR(16)` | NOT NULL (`INCOME` / `EXPENSE`) |
| `amount` | `DECIMAL(15,2)` | NOT NULL, `CHECK (amount > 0)` |
| `category` | `VARCHAR(50)` | NOT NULL |
| `description` | `VARCHAR(255)` | Optional |
| `transaction_date` | `DATE` | NOT NULL, indexed with `user_id` |
| `payment_method` | `VARCHAR(30)` | NOT NULL (`UPI`, `CASH`, `CARD`, `BANK_TRANSFER`, `WALLET`, `OTHER`) |
| `created_at` | `TIMESTAMPTZ` | NOT NULL |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL |

- **Income categories**: `Salary`, `Pocket Money`, `Scholarship`, `Freelancing`, `Business`, `Investment Returns`, `Other`
- **Expense categories**: `Food`, `Transportation`, `Education`, `Shopping`, `Entertainment`, `Healthcare`, `Bills`, `Rent`, `Subscriptions`, `Other`

### `budgets` (`V3__create_budgets_and_goals_tables.sql`)
| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `BIGSERIAL` | PK |
| `user_id` | `BIGINT` | FK -> `users(id)` ON DELETE CASCADE |
| `category` | `VARCHAR(50)` | NOT NULL |
| `budget_month` | `INTEGER` | NOT NULL (`1..12`) |
| `budget_year` | `INTEGER` | NOT NULL |
| `limit_amount` | `DECIMAL(15,2)` | NOT NULL, `CHECK (limit_amount > 0)` |
| `created_at` | `TIMESTAMPTZ` | NOT NULL |
| Unique Constraint | — | `(user_id, category, budget_month, budget_year)` |

### `savings_goals` (`V3__create_budgets_and_goals_tables.sql`)
| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `BIGSERIAL` | PK |
| `user_id` | `BIGINT` | FK -> `users(id)` ON DELETE CASCADE |
| `name` | `VARCHAR(120)` | NOT NULL |
| `target_amount` | `DECIMAL(15,2)` | NOT NULL, `CHECK (target_amount > 0)` |
| `current_amount` | `DECIMAL(15,2)` | NOT NULL, `DEFAULT 0.00`, `CHECK (current_amount >= 0)` |
| `target_date` | `DATE` | Optional |
| `status` | `VARCHAR(20)` | NOT NULL (`ACTIVE`, `COMPLETED`, `PAUSED`) |
| `created_at` | `TIMESTAMPTZ` | NOT NULL |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL |

---

## 4. API Endpoints

### Auth & Profile (Phase 3)
- `POST /api/auth/register` — Register user (BCrypt hash, duplicate-email -> `409 Conflict`), establishes session
- `POST /api/auth/login` — Authenticate with email/password, establishes HTTP session (`HttpOnly` cookie)
- `POST /api/auth/logout` — Invalidates session and clears cookie
- `GET /api/auth/me` — Returns current authenticated user info (or `401`)
- `GET /api/profile` — View profile
- `PUT /api/profile` — Update full name / monthly preference
- `PUT /api/profile/password` — Verify current password & update with BCrypt

### Transactions, Income & Expenses (Phase 4)
- `GET /api/transactions` — Paginated, sortable list with filters (`type`, `category`, `paymentMethod`, `startDate`, `endDate`, `search`)
- `POST /api/transactions` — Create income or expense
- `GET /api/transactions/{id}` — Get single owner-scoped transaction
- `PUT /api/transactions/{id}` — Update owner-scoped transaction
- `DELETE /api/transactions/{id}` — Delete owner-scoped transaction
- `GET /api/income` & `POST /api/income` — Thin view forcing `type=INCOME`
- `GET /api/expenses` & `POST /api/expenses` — Thin view forcing `type=EXPENSE`

### Budgets & Savings Goals (Phase 5)
- `GET /api/budgets?month=&year=` — List budgets with computed `spent`, `remaining`, `utilizationPercent`, `alertLevel` (`NORMAL` / `WARNING` >= 80% / `EXCEEDED` > 100%)
- `POST /api/budgets` — Create monthly category budget
- `PUT /api/budgets/{id}` — Update budget limit
- `DELETE /api/budgets/{id}` — Delete budget
- `GET /api/goals` — List goals with computed `progressPercent`
- `POST /api/goals` — Create savings goal
- `PUT /api/goals/{id}` — Update goal details
- `PATCH /api/goals/{id}/progress` — Add or set saved amount (auto-marks `COMPLETED` when `current >= target`)
- `DELETE /api/goals/{id}` — Delete goal

### Analytics (Phase 6)
- `GET /api/analytics/summary?startDate=&endDate=` — Total balance, total income, total expenses, monthly income, monthly expenses, monthly savings
- `GET /api/analytics/monthly?months=6` — Monthly income vs. expenses vs. savings series
- `GET /api/analytics/categories?type=EXPENSE&startDate=&endDate=` — Category totals and share percentages
- `GET /api/analytics/trends?startDate=&endDate=` — Weekly spending & savings trend + current month budget utilization

---

## 5. Error Response Shape (`@RestControllerAdvice`)
All `/api/**` errors return `application/json` without stack traces:
```json
{
  "timestamp": "2026-12-08T03:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/transactions",
  "fieldErrors": {
    "amount": "Amount must be greater than 0"
  }
}
```
- `400`: Bean validation / malformed JSON / invalid date or enum
- `401`: Unauthenticated request to protected `/api/**` endpoint
- `403`: Forbidden / CSRF failure
- `404`: Resource not found (also returned when accessing another user's resource ID to prevent ID enumeration)
- `409`: Duplicate email or duplicate `(category, month, year)` budget

---

## 6. Security Approach
- **Authentication**: Stateful Spring Security HTTP session (`JSESSIONID`, `HttpOnly`, `SameSite=Lax`, `Secure` in prod) — ideal for same-origin static frontend served by Spring Boot, avoiding `localStorage` JWT XSS risks.
- **Password Hashing**: `BCryptPasswordEncoder` (strength 10+).
- **CSRF**: `CookieCsrfTokenRepository.withHttpOnlyFalse()` (Spring Security 6 SPA-friendly `XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header on mutating requests), with `/api/auth/login` and `/api/auth/register` cleanly handled and verified in Phase 3 tests.
- **CORS**: Explicitly restricted to configured origins via `APP_CORS_ALLOWED_ORIGINS` (default `http://localhost:8080`).
- **Ownership**: Repository queries always include `AndUserId(userId)` or `WHERE t.user.id = :userId`.

---

## 7. Deployment Plan (Free-Tier Verified)
- **Local Development**: `mvn spring-boot:run` + local PostgreSQL (`psql`), no paid services.
- **Production Free Tier**:
  - **App**: Single **Render Free Web Service** running a multi-stage Java 21 `Dockerfile` (512 MB RAM, 750 hrs/mo, 15 min idle spin-down). *(Alternative: Koyeb Starter free instance, 512 MB RAM / 0.1 vCPU, 1 hr idle sleep, requires card verification.)*
  - **Database**: **Neon Free Tier PostgreSQL** (1 GB storage, 100 CU-hrs/mo, scales to zero after 5 min idle, no 30-day database expiry).
  - **Env Configuration**: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_CORS_ALLOWED_ORIGINS`, `SPRING_PROFILES_ACTIVE=prod`.
