# Entity-Relationship (ER) Diagram

**Database:** MySQL 8 (`payroll_db`)  
**Total Tables:** 13 normalized tables (DDL in [schema.sql](schema.sql), reference seed in [seed.sql](seed.sql))

```mermaid
erDiagram
    USERS ||--o| EMPLOYEES : "links to"
    DEPARTMENTS ||--o{ DESIGNATIONS : "has"
    DEPARTMENTS ||--o{ EMPLOYEES : "contains"
    DESIGNATIONS ||--o{ EMPLOYEES : "assigns"
    EMPLOYEES ||--o| SALARY_STRUCTURES : "has current"
    EMPLOYEES ||--o{ ATTENDANCE : "records"
    EMPLOYEES ||--o{ LEAVE_BALANCES : "holds"
    LEAVE_TYPES ||--o{ LEAVE_BALANCES : "defines"
    EMPLOYEES ||--o{ LEAVE_REQUESTS : "submits"
    LEAVE_TYPES ||--o{ LEAVE_REQUESTS : "categorizes"
    USERS ||--o{ LEAVE_REQUESTS : "reviews"
    PAYROLL_RUNS ||--o{ PAYSLIPS : "generates"
    EMPLOYEES ||--o{ PAYSLIPS : "receives"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar role "ADMIN, HR, EMPLOYEE"
        boolean active
        datetime created_at
        datetime updated_at
    }

    DEPARTMENTS {
        bigint id PK
        varchar code UK
        varchar name UK
        varchar description
        boolean active
        datetime created_at
    }

    DESIGNATIONS {
        bigint id PK
        bigint department_id FK
        varchar title
        varchar level
        boolean active
        datetime created_at
    }

    EMPLOYEES {
        bigint id PK
        bigint user_id FK "UNIQUE, nullable"
        varchar employee_code UK
        varchar first_name
        varchar last_name
        varchar email UK
        varchar phone
        date date_of_birth
        date date_of_joining
        varchar gender "MALE, FEMALE, OTHER"
        varchar address
        bigint department_id FK
        bigint designation_id FK
        varchar status "ACTIVE, INACTIVE, TERMINATED"
        varchar bank_name
        varchar bank_account_last4
        varchar pan_masked
        datetime created_at
        datetime updated_at
    }

    SALARY_STRUCTURES {
        bigint id PK
        bigint employee_id FK "UNIQUE"
        decimal basic_pay
        decimal hra
        decimal da
        decimal allowances
        date effective_from
        datetime updated_at
    }

    ATTENDANCE {
        bigint id PK
        bigint employee_id FK
        date attendance_date
        varchar status "PRESENT, ABSENT, HALF_DAY, LEAVE, HOLIDAY"
        time check_in
        time check_out
        varchar remarks
        bigint marked_by FK
        datetime created_at
    }

    LEAVE_TYPES {
        bigint id PK
        varchar code UK "CL, SL, EL, LOP"
        varchar name
        boolean is_paid
        decimal default_annual_quota
        boolean active
    }

    LEAVE_BALANCES {
        bigint id PK
        bigint employee_id FK
        bigint leave_type_id FK
        int leave_year
        decimal allocated_days
        decimal used_days
    }

    LEAVE_REQUESTS {
        bigint id PK
        bigint employee_id FK
        bigint leave_type_id FK
        date start_date
        date end_date
        decimal total_days
        varchar reason
        varchar status "PENDING, APPROVED, REJECTED, CANCELLED"
        bigint reviewed_by FK "nullable"
        datetime reviewed_at "nullable"
        varchar reviewer_comment
        datetime created_at
    }

    PAYROLL_SETTINGS {
        bigint id PK "single row id=1"
        decimal pf_employee_percent
        decimal pf_employer_percent
        decimal pf_wage_ceiling
        decimal esi_employee_percent
        decimal esi_employer_percent
        decimal esi_gross_ceiling
        decimal standard_deduction_annual
        int working_days_basis
        boolean tds_enabled
        bigint updated_by FK "nullable"
        datetime updated_at
    }

    TAX_SLABS {
        bigint id PK
        varchar tax_type "PT, TDS"
        decimal min_amount
        decimal max_amount "nullable = no limit"
        varchar rate_type "FLAT, PERCENT"
        decimal rate_value
        int sort_order
        boolean active
    }

    PAYROLL_RUNS {
        bigint id PK
        int pay_month
        int pay_year
        varchar status "DRAFT, FINALIZED"
        int total_employees
        decimal total_gross
        decimal total_deductions
        decimal total_net
        decimal total_employer_contrib
        bigint run_by FK
        datetime run_at
        bigint finalized_by FK "nullable"
        datetime finalized_at "nullable"
    }

    PAYSLIPS {
        bigint id PK
        bigint payroll_run_id FK
        bigint employee_id FK
        int pay_month
        int pay_year
        varchar emp_code_snapshot
        varchar emp_name_snapshot
        varchar dept_name_snapshot
        varchar desig_title_snapshot
        decimal basic_pay
        decimal hra
        decimal da
        decimal allowances
        decimal gross_pay
        decimal working_days
        decimal present_days
        decimal unpaid_leave_days
        decimal lop_amount
        decimal pf_wage_used
        decimal employee_pf
        decimal employee_esi
        decimal professional_tax
        decimal tds
        decimal total_deductions
        decimal employer_pf
        decimal employer_esi
        decimal net_pay
        text rule_snapshot_json
        boolean is_finalized
        datetime created_at
    }
```

## Key Integrity Constraints

| Table | Constraint | Purpose |
|---|---|---|
| `designations` | `UNIQUE (department_id, title)` | Prevents duplicate job titles within the same department |
| `attendance` | `UNIQUE (employee_id, attendance_date)` | Guarantees at most one attendance record per employee per day |
| `leave_balances` | `UNIQUE (employee_id, leave_type_id, leave_year)` | Tracks annual quota and usage cleanly |
| `payroll_runs` | `UNIQUE (pay_month, pay_year)` | Blocks duplicate monthly payroll runs |
| `payslips` | `UNIQUE (employee_id, pay_month, pay_year)` | Database-level guard against duplicate employee payroll |
| `payslips` | Snapshot columns + `is_finalized` | Keeps finalized payslips immutable even if salaries or tax rules change later |
