# RupeeRoot Design Specification — Aqua Breeze

## 1. Design Direction
- **Theme Name**: Aqua Breeze ("Fresh and clean")
- **Visual Character**: Calm, airy, high-legibility personal finance interface for students and young earners dealing in INR (`₹`).
- **Surface Hierarchy**: Ice-aqua canvas (`#F0FAFC`) with crisp white elevated cards (`#FFFFFF`), deep slate-teal typography (`#2F6470`), and bright cyan primary actions (`#3CC3DA`).
- **Iconography**: Clean 1.75px stroke inline SVGs (Lucide-style). **No emojis as UI icons.**

---

## 2. Design Tokens (CSS Variables)

```css
:root {
  /* Backgrounds & Surfaces */
  --bg-page: #F0FAFC;
  --bg-surface: #FFFFFF;
  --bg-surface-subtle: #E5F6FA;
  --bg-hover: #DCF3F8;

  /* Text */
  --text-primary: #2F6470;
  --text-secondary: #4D7D88;
  --text-muted: #6E98A2;
  --text-on-accent: #2F6470;
  --text-on-dark: #FFFFFF;

  /* Brand & Actions */
  --accent-primary: #3CC3DA;
  --accent-primary-hover: #2BB2C9;
  --accent-primary-active: #229DB3;
  --accent-soft: rgba(60, 195, 218, 0.16);

  /* Semantic Status (Finance) */
  --status-income: #1F8A68;
  --status-income-bg: #E6F6F0;
  --status-expense: #C94A5A;
  --status-expense-bg: #FCECEF;
  --status-warning: #C27D1A;
  --status-warning-bg: #FEF5E6;
  --status-info: #2589A8;
  --status-info-bg: #E6F4F8;

  /* Borders & Dividers */
  --border-subtle: rgba(47, 100, 112, 0.14);
  --border-strong: rgba(47, 100, 112, 0.28);
  --focus-ring: 0 0 0 3px rgba(60, 195, 218, 0.35);

  /* Typography */
  --font-sans: 'Plus Jakarta Sans', 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  --font-mono: 'JetBrains Mono', ui-monospace, SFMono-Regular, monospace;

  /* Type Scale */
  --text-xs: 0.75rem;      /* 12px */
  --text-sm: 0.875rem;     /* 14px */
  --text-base: 1rem;       /* 16px */
  --text-lg: 1.125rem;     /* 18px */
  --text-xl: 1.25rem;      /* 20px */
  --text-2xl: 1.5rem;      /* 24px */
  --text-3xl: 2rem;        /* 32px */
  --text-hero: 2.75rem;    /* 44px */

  /* Spacing Scale (4px base) */
  --space-1: 0.25rem;
  --space-2: 0.5rem;
  --space-3: 0.75rem;
  --space-4: 1rem;
  --space-5: 1.25rem;
  --space-6: 1.5rem;
  --space-8: 2rem;
  --space-10: 2.5rem;
  --space-12: 3rem;

  /* Radii */
  --radius-sm: 8px;
  --radius-md: 10px;       /* Primary buttons, inputs */
  --radius-lg: 16px;       /* Cards, modals */
  --radius-full: 9999px;   /* Badges, pills */

  /* Shadows */
  --shadow-card: 0 4px 16px rgba(47, 100, 112, 0.08);
  --shadow-card-hover: 0 8px 24px rgba(47, 100, 112, 0.12);
  --shadow-modal: 0 16px 40px rgba(47, 100, 112, 0.18);

  /* Layout */
  --sidebar-width: 248px;
  --header-height: 64px;
  --container-max: 1200px;
}
```

---

## 3. Typography & Number Formatting
- **Primary Font**: `Plus Jakarta Sans` (with `Inter` / system sans fallback).
- **Financial Figures**: Always render INR amounts with `font-variant-numeric: tabular-nums;`, prefix `₹`, and Indian grouping (`en-IN`, e.g., `₹24,500` or `₹24,500.00`).
- **Contrast**: `#2F6470` on `#F0FAFC` exceeds 6:1 contrast; `#2F6470` on `#3CC3DA` buttons matches the reference swatch and keeps button labels legible without pure black/white clash.

---

## 4. Core Components
1. **Cards (`.rr-card`)**
   - Background `--bg-surface`, border `1px solid var(--border-subtle)`, radius `--radius-lg`, padding `--space-5` to `--space-6`, shadow `--shadow-card`.
   - Balance highlight card matches the reference preview: muted label (`Total balance`), bold `₹24,500` figure, right-aligned primary action button (`Add expense`).
2. **Buttons (`.rr-btn`)**
   - **Primary (`.rr-btn-primary`)**: `--accent-primary` fill, `--text-on-accent` (`#2F6470`), font-weight `600`, radius `--radius-md`, min-height `40px`, padding `10px 18px`.
   - **Secondary (`.rr-btn-secondary`)**: `--bg-surface` fill, `1px solid var(--border-strong)`, `--text-primary` text.
   - **Ghost (`.rr-btn-ghost`)**: Transparent fill, `--hover: var(--bg-hover)`.
   - **Danger (`.rr-btn-danger`)**: `--status-expense-bg` fill, `--status-expense` text (or solid `--status-expense` with white text for modal delete confirmation).
   - Disabled state: `opacity: 0.55; cursor: not-allowed;` (used for double-submit prevention).
3. **Inputs & Selects (`.rr-input`, `.rr-select`)**
   - Background `--bg-surface`, `1px solid var(--border-subtle)`, radius `--radius-md`, height `42px`, `--text-primary`, focus state uses `--focus-ring` and `--accent-primary` border.
   - Inline field validation messages in `--status-expense` (`--text-xs`).
4. **Tables (`.rr-table`)**
   - Header row in `--bg-surface-subtle` (`--text-secondary`, uppercase `--text-xs`, letter-spacing `0.04em`).
   - Row hover `--bg-page`, right-aligned tabular numeric amount column, compact action icons (Edit / Delete).
   - Mobile (< 768px): horizontal scroll wrapper or stacked transaction card list so there is zero page overflow.
5. **Modals (`.rr-modal`)**
   - Centered dialog (`max-width: 480px`), `--bg-surface`, `--radius-lg`, `--shadow-modal`, backdrop `rgba(47, 100, 112, 0.35)`. Closes on `Esc` and backdrop click.
6. **Toasts (`.rr-toast`)**
   - Bottom-right stack on desktop, top-center on mobile; semantic left border (`--status-income`, `--status-expense`, `--accent-primary`), auto-dismiss after 4s.
7. **Badges & Progress Bars**
   - **Category / Status Pills**: `--radius-full`, soft semantic tint background + dark semantic text.
   - **Budget / Goal Progress Bar**: Track `--bg-surface-subtle`, fill `--accent-primary` (< 80%), `--status-warning` (80%–99%), `--status-expense` (>= 100%).
8. **Chart.js Palette**
   - Categorical slice colors (harmonized with Aqua Breeze):
     `['#3CC3DA', '#2F6470', '#1F8A68', '#5ED3E6', '#F2A93B', '#E06D7A', '#7AB8C4', '#3D8FA1', '#95DCE8', '#527B85']`
   - Monthly Bar/Line chart: Income `#1F8A68`, Expense `#C94A5A`, Savings `#3CC3DA`. Gridlines `rgba(47, 100, 112, 0.08)`, tick labels `#4D7D88`.

---

## 5. Layout & Breakpoints
- **Breakpoints**:
  - **Mobile**: `< 768px` (single column, top bar + slide-over drawer or bottom/hamburger nav, 0px horizontal overflow)
  - **Tablet**: `768px – 1023px` (2-column KPI grid, collapsible sidebar)
  - **Desktop**: `>= 1024px` (fixed `--sidebar-width` left sidebar + top header + 4-column KPI strip + 2-column chart/list grid)
- **Pages**:
  - **Public**: Landing (`/`), Login (`/login.html`), Register (`/register.html`)
  - **Authenticated App**: Dashboard (`/dashboard.html`), Transactions (`/transactions.html`), Budgets (`/budgets.html`), Goals (`/goals.html`), Analytics (`/analytics.html`), Profile (`/profile.html`)
