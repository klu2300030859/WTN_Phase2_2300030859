-- ============================================================================
-- Employee Management and Payroll System - Seed Reference Data (Flyway V2)
-- Demo user accounts are seeded safely via DataSeeder using BCrypt + env vars.
-- ============================================================================

INSERT INTO departments (id, code, name, description, active) VALUES
    (1, 'ENG', 'Engineering', 'Software development, QA, and platform operations', TRUE),
    (2, 'HR',  'Human Resources', 'Talent acquisition, people operations, and payroll', TRUE),
    (3, 'FIN', 'Finance', 'Accounting, compliance, and financial planning', TRUE),
    (4, 'OPS', 'Operations', 'Facilities, logistics, and customer support', TRUE);

INSERT INTO designations (id, department_id, title, level, active) VALUES
    (1, 1, 'Software Engineer',        'L1', TRUE),
    (2, 1, 'Senior Software Engineer', 'L2', TRUE),
    (3, 1, 'Tech Lead',                'L3', TRUE),
    (4, 2, 'HR Executive',             'L1', TRUE),
    (5, 2, 'HR Manager',               'L3', TRUE),
    (6, 3, 'Accountant',               'L1', TRUE),
    (7, 3, 'Senior Accountant',        'L2', TRUE),
    (8, 4, 'Operations Executive',     'L1', TRUE),
    (9, 4, 'Support Associate',        'L1', TRUE);

INSERT INTO leave_types (id, code, name, is_paid, default_annual_quota, active) VALUES
    (1, 'CL',  'Casual Leave', TRUE,  12.0, TRUE),
    (2, 'SL',  'Sick Leave',   TRUE,  10.0, TRUE),
    (3, 'EL',  'Earned Leave', TRUE,  15.0, TRUE),
    (4, 'LOP', 'Loss of Pay',  FALSE,  0.0, TRUE);

INSERT INTO payroll_settings (
    id, pf_employee_percent, pf_employer_percent, pf_wage_ceiling,
    esi_employee_percent, esi_employer_percent, esi_gross_ceiling,
    standard_deduction_annual, working_days_basis, tds_enabled
) VALUES (
    1, 12.00, 12.00, 15000.00,
    0.75, 3.25, 21000.00,
    50000.00, 0, TRUE
);

-- Professional Tax (Monthly flat slabs)
INSERT INTO tax_slabs (tax_type, min_amount, max_amount, rate_type, rate_value, sort_order, active) VALUES
    ('PT', 0.00,     10000.00, 'FLAT', 0.00,   1, TRUE),
    ('PT', 10000.01, 15000.00, 'FLAT', 150.00, 2, TRUE),
    ('PT', 15000.01, NULL,     'FLAT', 200.00, 3, TRUE);

-- Simplified Income Tax / TDS (Annual progressive percent slabs)
INSERT INTO tax_slabs (tax_type, min_amount, max_amount, rate_type, rate_value, sort_order, active) VALUES
    ('TDS', 0.00,       300000.00,  'PERCENT', 0.00,  1, TRUE),
    ('TDS', 300000.01,  600000.00,  'PERCENT', 5.00,  2, TRUE),
    ('TDS', 600000.01,  1000000.00, 'PERCENT', 10.00, 3, TRUE),
    ('TDS', 1000000.01, NULL,       'PERCENT', 20.00, 4, TRUE);
