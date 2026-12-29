-- ============================================================================
-- Employee Management and Payroll System - MySQL 8 Schema (Flyway V1)
-- ============================================================================

CREATE TABLE users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(60)  NOT NULL,
    email           VARCHAR(120) NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'HR', 'EMPLOYEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE departments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(20)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(255) NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_departments_code UNIQUE (code),
    CONSTRAINT uk_departments_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE designations (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id   BIGINT       NOT NULL,
    title           VARCHAR(100) NOT NULL,
    level           VARCHAR(40)  NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_designations_dept_title UNIQUE (department_id, title),
    CONSTRAINT fk_designations_dept FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE employees (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NULL,
    employee_code       VARCHAR(30)  NOT NULL,
    first_name          VARCHAR(60)  NOT NULL,
    last_name           VARCHAR(60)  NOT NULL,
    email               VARCHAR(120) NOT NULL,
    phone               VARCHAR(20)  NULL,
    date_of_birth       DATE         NULL,
    date_of_joining     DATE         NOT NULL,
    gender              VARCHAR(15)  NULL,
    address             VARCHAR(255) NULL,
    department_id       BIGINT       NOT NULL,
    designation_id      BIGINT       NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    bank_name           VARCHAR(100) NULL,
    bank_account_last4  VARCHAR(4)   NULL,
    pan_masked          VARCHAR(10)  NULL,
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_employees_user UNIQUE (user_id),
    CONSTRAINT uk_employees_code UNIQUE (employee_code),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT chk_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'TERMINATED')),
    CONSTRAINT chk_employees_gender CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER')),
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_employees_dept FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_desig FOREIGN KEY (designation_id) REFERENCES designations (id),
    INDEX idx_employees_dept (department_id),
    INDEX idx_employees_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE salary_structures (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id     BIGINT        NOT NULL,
    basic_pay       DECIMAL(12,2) NOT NULL,
    hra             DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    da              DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    allowances      DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    effective_from  DATE          NOT NULL,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_salary_employee UNIQUE (employee_id),
    CONSTRAINT fk_salary_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE attendance (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id     BIGINT       NOT NULL,
    attendance_date DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    check_in        TIME         NULL,
    check_out       TIME         NULL,
    remarks         VARCHAR(255) NULL,
    marked_by       BIGINT       NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_attendance_emp_date UNIQUE (employee_id, attendance_date),
    CONSTRAINT chk_attendance_status CHECK (status IN ('PRESENT', 'ABSENT', 'HALF_DAY', 'LEAVE', 'HOLIDAY')),
    CONSTRAINT fk_attendance_emp FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_attendance_user FOREIGN KEY (marked_by) REFERENCES users (id),
    INDEX idx_attendance_date (attendance_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE leave_types (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    code                 VARCHAR(15)  NOT NULL,
    name                 VARCHAR(60)  NOT NULL,
    is_paid              BOOLEAN      NOT NULL DEFAULT TRUE,
    default_annual_quota DECIMAL(5,1) NOT NULL DEFAULT 0.0,
    active               BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_leave_types_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE leave_balances (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id     BIGINT       NOT NULL,
    leave_type_id   BIGINT       NOT NULL,
    leave_year      INT          NOT NULL,
    allocated_days  DECIMAL(5,1) NOT NULL DEFAULT 0.0,
    used_days       DECIMAL(5,1) NOT NULL DEFAULT 0.0,
    CONSTRAINT uk_leave_balance UNIQUE (employee_id, leave_type_id, leave_year),
    CONSTRAINT fk_lb_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_lb_type FOREIGN KEY (leave_type_id) REFERENCES leave_types (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE leave_requests (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id      BIGINT       NOT NULL,
    leave_type_id    BIGINT       NOT NULL,
    start_date       DATE         NOT NULL,
    end_date         DATE         NOT NULL,
    total_days       DECIMAL(5,1) NOT NULL,
    reason           VARCHAR(255) NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reviewed_by      BIGINT       NULL,
    reviewed_at      DATETIME     NULL,
    reviewer_comment VARCHAR(255) NULL,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_lr_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT fk_lr_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_lr_type FOREIGN KEY (leave_type_id) REFERENCES leave_types (id),
    CONSTRAINT fk_lr_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id),
    INDEX idx_lr_status (status),
    INDEX idx_lr_dates (start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payroll_settings (
    id                        BIGINT PRIMARY KEY,
    pf_employee_percent       DECIMAL(5,2)  NOT NULL DEFAULT 12.00,
    pf_employer_percent       DECIMAL(5,2)  NOT NULL DEFAULT 12.00,
    pf_wage_ceiling           DECIMAL(12,2) NOT NULL DEFAULT 15000.00,
    esi_employee_percent      DECIMAL(5,2)  NOT NULL DEFAULT 0.75,
    esi_employer_percent      DECIMAL(5,2)  NOT NULL DEFAULT 3.25,
    esi_gross_ceiling         DECIMAL(12,2) NOT NULL DEFAULT 21000.00,
    standard_deduction_annual DECIMAL(12,2) NOT NULL DEFAULT 50000.00,
    working_days_basis        INT           NOT NULL DEFAULT 0,
    tds_enabled               BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_by                BIGINT        NULL,
    updated_at                DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ps_user FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE tax_slabs (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tax_type    VARCHAR(10)   NOT NULL,
    min_amount  DECIMAL(12,2) NOT NULL,
    max_amount  DECIMAL(12,2) NULL,
    rate_type   VARCHAR(10)   NOT NULL,
    rate_value  DECIMAL(12,2) NOT NULL,
    sort_order  INT           NOT NULL DEFAULT 1,
    active      BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_ts_type CHECK (tax_type IN ('PT', 'TDS')),
    CONSTRAINT chk_ts_rate_type CHECK (rate_type IN ('FLAT', 'PERCENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payroll_runs (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    pay_month              INT           NOT NULL,
    pay_year               INT           NOT NULL,
    status                 VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    total_employees        INT           NOT NULL DEFAULT 0,
    total_gross            DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    total_deductions       DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    total_net              DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    total_employer_contrib DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    run_by                 BIGINT        NOT NULL,
    run_at                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finalized_by           BIGINT        NULL,
    finalized_at           DATETIME      NULL,
    CONSTRAINT uk_payroll_run_month_year UNIQUE (pay_month, pay_year),
    CONSTRAINT chk_pr_month CHECK (pay_month BETWEEN 1 AND 12),
    CONSTRAINT chk_pr_status CHECK (status IN ('DRAFT', 'FINALIZED')),
    CONSTRAINT fk_pr_run_by FOREIGN KEY (run_by) REFERENCES users (id),
    CONSTRAINT fk_pr_finalized_by FOREIGN KEY (finalized_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payslips (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    payroll_run_id        BIGINT        NOT NULL,
    employee_id           BIGINT        NOT NULL,
    pay_month             INT           NOT NULL,
    pay_year              INT           NOT NULL,
    -- Frozen snapshot fields (unaffected by later edits to salary/settings)
    emp_code_snapshot     VARCHAR(30)   NOT NULL,
    emp_name_snapshot     VARCHAR(130)  NOT NULL,
    dept_name_snapshot    VARCHAR(100)  NOT NULL,
    desig_title_snapshot  VARCHAR(100)  NOT NULL,
    basic_pay             DECIMAL(12,2) NOT NULL,
    hra                   DECIMAL(12,2) NOT NULL,
    da                    DECIMAL(12,2) NOT NULL,
    allowances            DECIMAL(12,2) NOT NULL,
    gross_pay             DECIMAL(12,2) NOT NULL,
    working_days          DECIMAL(5,1)  NOT NULL,
    present_days          DECIMAL(5,1)  NOT NULL DEFAULT 0.0,
    unpaid_leave_days     DECIMAL(5,1)  NOT NULL DEFAULT 0.0,
    lop_amount            DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    pf_wage_used          DECIMAL(12,2) NOT NULL,
    employee_pf           DECIMAL(12,2) NOT NULL,
    employee_esi          DECIMAL(12,2) NOT NULL,
    professional_tax      DECIMAL(12,2) NOT NULL,
    tds                   DECIMAL(12,2) NOT NULL,
    total_deductions      DECIMAL(12,2) NOT NULL,
    employer_pf           DECIMAL(12,2) NOT NULL,
    employer_esi          DECIMAL(12,2) NOT NULL,
    net_pay               DECIMAL(12,2) NOT NULL,
    rule_snapshot_json    TEXT          NULL,
    is_finalized          BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_payslip_emp_month_year UNIQUE (employee_id, pay_month, pay_year),
    CONSTRAINT fk_payslip_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs (id),
    CONSTRAINT fk_payslip_emp FOREIGN KEY (employee_id) REFERENCES employees (id),
    INDEX idx_payslips_period (pay_year, pay_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
