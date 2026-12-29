# PayFlow — Employee Management & Payroll System

A clean, full-stack **Employee Management and Payroll System** built as a training project using **Java 17, Spring Boot 3, Spring Security (JWT), React (Vite), Tailwind CSS, and MySQL 8**.

---

## Features & Modules

1. **Login & Role-Based Access (`ADMIN`, `HR`, `EMPLOYEE`)** — BCrypt password hashing, stateless JWT Bearer tokens, Admin user management, password change/reset.
2. **Departments & Designations** — CRUD with soft activation toggles and per-department designation uniqueness.
3. **Employee Management** — Add, view, edit, deactivate, search, filter, paginate, cascading department/designation selectors, and Employee self-profile view.
4. **Attendance Tracking** — Daily marking, bulk daily sheet (*Mark All Present*), time validation, monthly org & personal summaries.
5. **Leave Management** — Paid (`CL`, `SL`, `EL`) & unpaid (`LOP`) leaves, annual balances, overlap prevention, HR approve/reject workflow, cross-month LOP day calculation.
6. **Payroll Engine & Settings** — Configurable PF/ESI rates & ceilings, PT & TDS slabs, salary structures, monthly payroll runs (`DRAFT` → `FINALIZED`), duplicate blocking, and immutable finalized snapshots using `BigDecimal`.
7. **Payslips & PDF Export** — Snapshot-locked payslip viewer and downloadable A4 PDF payslips (OpenPDF).
8. **Role-Aware Dashboard** — Org KPIs, Department Split donut chart, and Monthly Payroll Cost bar chart (Recharts) for Admin/HR; personal summary and leave-balance chart for Employees.
9. **Reports & CSV Export** — Employee directory and finalized payroll summary tables with formula-safe CSV export.

---

## Project Structure

```text
payroll System/
├── backend/                  # Spring Boot 3 + Maven (Java 17)
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/     # Flyway V1__schema.sql & V2__seed.sql
├── frontend/                 # React 18 + Vite + Tailwind CSS + Recharts
├── docs/
│   ├── schema.sql            # Standalone MySQL 8 schema DDL
│   ├── seed.sql              # Standalone reference seed SQL
│   ├── er-diagram.md         # Mermaid ER diagram & constraints
│   └── project-report.md     # Objective, architecture, modules, future scope
├── .env.example              # Environment variables template
└── docker-compose.yml        # Optional MySQL 8 container
```

---

## Setup Instructions

### Prerequisites
- **Java 17+** (tested with JDK 21 targeting release 17)
- **Apache Maven 3.9+**
- **Node.js 18+** & **npm**
- **MySQL 8** (installed locally **or** via Docker Compose)

### 1. Configure Environment Variables
Copy `.env.example` to `backend/.env` and fill in your values (never commit real secrets):

```powershell
Copy-Item .env.example backend\.env
```

Key variables in `backend/.env`:
- `DB_URL` — JDBC URL (defaults to `jdbc:mysql://localhost:3306/payroll_db?...`)
- `DB_USERNAME` / `DB_PASSWORD` — MySQL credentials
- `JWT_SECRET` — Random string/Base64 key **at least 32 bytes long**
- `SEED_ENABLED=true` — Enables automatic seeding of demo users, 12 employees, attendance, leaves, salary bands, and 1 finalized payroll run on first startup
- `SEED_ADMIN_PASSWORD`, `SEED_HR_PASSWORD`, `SEED_EMPLOYEE_PASSWORD` — Passwords used when creating the 3 demo logins (hashed with BCrypt before saving)

Generate a strong `JWT_SECRET` in PowerShell:
```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
```

### 2. Start MySQL 8
**Option A — Docker Compose:**
```powershell
$env:DB_PASSWORD="your_mysql_password"
docker compose up -d
```

**Option B — Local MySQL 8:**
Create the database (Flyway will create all tables and reference data automatically on backend startup):
```sql
CREATE DATABASE payroll_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 3. Run the Backend
```powershell
cd backend
mvn spring-boot:run
```
- API base URL: `http://localhost:8080/api`
- Swagger UI (with Bearer JWT "Authorize" button): `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON spec: `http://localhost:8080/v3/api-docs`

### 4. Run the Frontend
In a separate terminal:
```powershell
cd frontend
npm install
npm run dev
```
- App URL: `http://localhost:5173` (Vite proxies `/api` to `http://localhost:8080`).

---

## Demo Login Accounts

When `SEED_ENABLED=true` and the three `SEED_*_PASSWORD` env vars are set in `backend/.env`, `DataSeeder` creates these demo accounts (stored as **BCrypt** hashes):

| Role | Username | Email | Password Source | Linked Employee |
|---|---|---|---|---|
| **ADMIN** | `admin` | `admin@payroll-demo.local` | `SEED_ADMIN_PASSWORD` | — |
| **HR** | `hr.manager` | `priya.nair@payroll-demo.local` | `SEED_HR_PASSWORD` | Priya Nair (`EMP002`) |
| **EMPLOYEE** | `employee` | `aarav.sharma@payroll-demo.local` | `SEED_EMPLOYEE_PASSWORD` | Aarav Sharma (`EMP001`) |

> **Seeded Demo Data:** 4 departments, 9 designations, 12 employees with varied salaries (covering ESI `<= ₹21,000`, uncapped PF, capped PF at `₹15,000`, and progressive TDS), previous month's attendance, leave balances, an approved `LOP` leave for `EMP007`, 2 pending leave requests, and **1 finalized payroll run** for the previous month.

---

## Running Automated Tests

All backend unit and integration tests run against an in-memory H2 (MySQL-mode) database — no running MySQL required:

```powershell
cd backend
mvn test
```

Build the frontend production bundle:
```powershell
cd frontend
npm run build
```

---

## API Endpoint Overview

| Module | Base Path | Access |
|---|---|---|
| Health | `GET /api/health` | Public |
| Auth | `/api/auth/login`, `/me`, `/change-password` | Public login / Authenticated |
| Users | `/api/users` | `ADMIN` |
| Departments & Designations | `/api/departments`, `/api/designations` | `ADMIN` write, `HR` read |
| Employees | `/api/employees` (`/me`, `/{id}`) | `HR` write, `ADMIN` read, `EMPLOYEE` own only |
| Attendance | `/api/attendance` (`/daily`, `/bulk`, `/summary`, `/me`) | `HR` write, `ADMIN` read, `EMPLOYEE` own only |
| Leaves | `/api/leaves` (`/types`, `/balances`, `/me`, `/{id}/review`) | `EMPLOYEE`/`HR` apply, `HR` approve/reject, `ADMIN` read |
| Payroll Settings & Slabs | `/api/payroll/settings` (`/slabs/{type}`) | `ADMIN` write, `HR` read |
| Salary Structures | `/api/payroll/salaries` | `HR` write, `ADMIN` read |
| Payroll Runs | `/api/payroll/runs` (`/{id}/finalize`) | `HR` write, `ADMIN` read |
| Payslips & PDF | `/api/payslips` (`/me`, `/{id}`, `/{id}/pdf`) | `ADMIN`/`HR` all, `EMPLOYEE` own finalized only |
| Dashboard | `/api/dashboard/org`, `/api/dashboard/me` | `ADMIN`/`HR` org, Authenticated personal |
| Reports & CSV | `/api/reports/employees(/csv)`, `/payroll(/csv)` | `ADMIN` / `HR` |

Full interactive documentation is available at `http://localhost:8080/swagger-ui.html`.

---

## Deliverables Index
- [ER Diagram](docs/er-diagram.md)
- [Database Schema (MySQL 8)](docs/schema.sql)
- [Reference Seed Data](docs/seed.sql)
- [Project Report](docs/project-report.md)
