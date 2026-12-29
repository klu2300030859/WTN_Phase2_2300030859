# Project Report: Employee Management and Payroll System (PayFlow)

## 1. Objective
To design and build a clean, secure, full-stack **Employee Management and Payroll System** that automates core HR workflows — employee records, daily attendance, leave management, statutory payroll calculation (PF, ESI, PT, TDS, and Loss of Pay), PDF payslip generation, executive dashboards, and CSV reporting — using industry-standard layered architecture that is easy to maintain and explain in a project review.

## 2. Technology Stack
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Data JPA (Hibernate), Spring Security 6 with JWT (`jjwt 0.12.6`), Bean Validation, Flyway, OpenPDF 2.0.3
- **Frontend:** React 18 (Vite), Tailwind CSS, React Router, Axios, Lucide Icons, Recharts
- **Database:** MySQL 8 (with H2 MySQL-mode profile for automated tests)
- **Build & Documentation:** Maven, Swagger/OpenAPI (`springdoc-openapi 2.6.0`), Mermaid ER Diagram

## 3. System Architecture

The application follows a classic **3-tier REST architecture** with strict **layered separation** inside the backend:

```text
React (Vite) SPA  ──(JSON / Bearer JWT)──►  Spring Security (JwtAuthFilter)
                                                    │
                                                    ▼
                                              Controllers (@Valid DTOs)
                                                    │
                                                    ▼
                                              Services (Business Rules, Payroll Engine & Ownership Checks)
                                                    │
                                                    ▼
                                              Spring Data JPA Repositories
                                                    │
                                                    ▼
                                              MySQL 8 Database (Flyway Managed)
```

- **Controllers** validate input DTOs and return HTTP responses (never exposing JPA entities directly).
- **Services** enforce business invariants, role/ownership isolation, and transaction boundaries.
- **GlobalExceptionHandler** (`@RestControllerAdvice`) translates errors into a single consistent JSON format.
- **PayrollCalculationService** is a pure, stateless `BigDecimal` calculator with zero database dependencies, making it straightforward to test and audit.

## 4. Roles & Access Control
| Role | Primary Responsibilities |
|---|---|
| **ADMIN** | Manages user accounts/roles, departments, designations, and configurable payroll settings/tax slabs; read-only visibility across employees, attendance, leaves, payroll, payslips, dashboard, and reports. |
| **HR** | Manages employees, salary structures, daily/bulk attendance, leave approvals/rejections, monthly payroll runs & finalization, payslips, dashboard, and CSV reports. |
| **EMPLOYEE** | Views own profile, own monthly attendance, and own finalized payslips (with PDF download); checks leave balances and applies/cancels own pending leaves; blocked (`403`) from all other users' records and admin/HR endpoints. |

## 5. Modules Implemented
1. **Authentication & RBAC:** BCrypt password hashing, stateless JWT Bearer authentication, login/change-password flows, and Admin user management (search, filter, paginate, role updates, reset password, activate/deactivate).
2. **Departments & Designations:** Soft-toggle CRUD with per-department designation uniqueness.
3. **Employee Management:** Add, view, edit, deactivate, search, filter, and paginate employee records with cascading department/designation selectors and masked bank/PAN details.
4. **Attendance Tracking:** Daily attendance sheet (single + bulk save with *Mark All Present* helper), check-in/out time validation, duplicate-date prevention, and monthly summaries (`Effective Present = PRESENT + 0.5 × HALF_DAY`).
5. **Leave Management:** Paid (`CL`, `SL`, `EL`) and unpaid (`LOP`) leave types, automatic yearly balance initialization, overlap detection, balance deduction strictly on HR approval, and exact cross-month `LOP` day calculation for payroll.
6. **Payroll Engine & Settings:** Admin-configurable PF/ESI percentages and ceilings, standard deduction, working-days basis, TDS toggle, and dynamic PT/TDS slab tables; HR salary structures and monthly payroll generation (`DRAFT` → `FINALIZED`).
7. **Payslips & PDF Export:** Snapshot-locked finalized payslips with printable detail modal and downloadable A4 PDF generated via OpenPDF.
8. **Role-Aware Dashboard:** Organization KPIs and Recharts visualizations (department split donut + monthly payroll cost bar chart) for Admin/HR; personal KPIs and leave-balance chart for Employees.
9. **Reports & CSV Export:** Employee directory and finalized payroll summary preview tables with RFC-4180 formula-safe CSV export.

## 6. Payroll Rules & Financial Integrity
- **Precision:** Every monetary value uses `BigDecimal` (SQL `DECIMAL(12,2)`) with `RoundingMode.HALF_UP`.
- **Gross Earnings:** `Basic + HRA + DA + Allowances`
- **Loss of Pay (LOP):** `(Gross / Working Days) × Approved Unpaid Leave Days`
- **PF:** `12%` of `min(Basic, ₹15,000)` (configurable wage ceiling)
- **ESI:** Employee `0.75%`, Employer `3.25%` only when `Gross <= ₹21,000` (configurable threshold)
- **PT & TDS:** Configurable monthly flat PT slabs and annual progressive TDS slabs (divided by 12)
- **Net Pay:** `max(0, Gross − LOP − Employee Deductions)`
- **Employer Contributions:** Displayed separately; never deducted from Net Pay
- **Duplicate Guard:** `UNIQUE(pay_month, pay_year)` on `payroll_runs` and `UNIQUE(employee_id, pay_month, pay_year)` on `payslips`
- **Immutability:** Finalized payslips store full frozen snapshots (employee details, amounts, and rule JSON); future edits to salaries or settings never alter past finalized payslips.

## 7. Security & Automated Testing
- BCrypt password hashing; zero secrets or real passwords committed in source code (all loaded from `.env`).
- Service-layer IDOR checks enforce that Employees can access only their own profile, attendance, leaves, and finalized payslips.
- CSV export prefixes potentially dangerous leading characters (`=`, `+`, `-`, `@`) to protect against spreadsheet formula injection.
- **26 automated JUnit 5 tests** across 9 test classes verify:
  - JWT login, wrong password (`401`), deactivated login (`403`), BCrypt storage, Admin/HR/Employee RBAC boundaries
  - Employee cross-record isolation (`403`)
  - Leave overlap conflict (`409`), balance deduction on approval, cross-month LOP day calculation
  - `BigDecimal` payroll math (ESI ₹21,000 boundary, PF ceiling cap, progressive TDS, LOP floor)
  - Duplicate payroll blocking (`409`) and finalized payslip immutability after salary + settings changes
  - Valid `%PDF-` payslip export and `text/csv` report exports

## 8. Future Scope
- **Email notifications:** Send automated payslip PDFs and leave approval/rejection emails.
- **Refresh tokens & audit logs:** Short-lived access tokens with rotating refresh tokens and a dedicated admin audit trail table.
- **Multi-state PT & tax regime selector:** Support Old vs. New tax regimes and state-wise Professional Tax rules.
- **Reimbursements & bonuses:** Variable earnings/deductions per payroll run (incentives, arrears, loan EMIs).
- **Biometric / SSO integration:** Import attendance from CSV/biometric devices and add OAuth2/SSO login.
- **Dockerized CI/CD:** Containerized frontend/backend deployment with automated GitHub Actions test pipelines.
