package com.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payslips",
        uniqueConstraints = @UniqueConstraint(name = "uk_payslip_emp_month_year", columnNames = {"employee_id", "pay_month", "pay_year"})
)
public class Payslip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pay_month", nullable = false)
    private int payMonth;

    @Column(name = "pay_year", nullable = false)
    private int payYear;

    // Frozen snapshot fields: unaffected by later changes to employee/salary/settings
    @Column(name = "emp_code_snapshot", nullable = false, length = 30)
    private String empCodeSnapshot;

    @Column(name = "emp_name_snapshot", nullable = false, length = 130)
    private String empNameSnapshot;

    @Column(name = "dept_name_snapshot", nullable = false, length = 100)
    private String deptNameSnapshot;

    @Column(name = "desig_title_snapshot", nullable = false, length = 100)
    private String desigTitleSnapshot;

    @Column(name = "basic_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicPay;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal hra;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal da;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal allowances;

    @Column(name = "gross_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossPay;

    @Column(name = "working_days", nullable = false, precision = 5, scale = 1)
    private BigDecimal workingDays;

    @Column(name = "present_days", nullable = false, precision = 5, scale = 1)
    private BigDecimal presentDays;

    @Column(name = "unpaid_leave_days", nullable = false, precision = 5, scale = 1)
    private BigDecimal unpaidLeaveDays;

    @Column(name = "lop_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal lopAmount;

    @Column(name = "pf_wage_used", nullable = false, precision = 12, scale = 2)
    private BigDecimal pfWageUsed;

    @Column(name = "employee_pf", nullable = false, precision = 12, scale = 2)
    private BigDecimal employeePf;

    @Column(name = "employee_esi", nullable = false, precision = 12, scale = 2)
    private BigDecimal employeeEsi;

    @Column(name = "professional_tax", nullable = false, precision = 12, scale = 2)
    private BigDecimal professionalTax;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal tds;

    @Column(name = "total_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "employer_pf", nullable = false, precision = 12, scale = 2)
    private BigDecimal employerPf;

    @Column(name = "employer_esi", nullable = false, precision = 12, scale = 2)
    private BigDecimal employerEsi;

    @Column(name = "net_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal netPay;

    @Column(name = "rule_snapshot_json", columnDefinition = "TEXT")
    private String ruleSnapshotJson;

    @Column(name = "is_finalized", nullable = false)
    private boolean finalized = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Payslip() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public BigDecimal getTotalEmployerContributions() {
        return employerPf.add(employerEsi);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PayrollRun getPayrollRun() { return payrollRun; }
    public void setPayrollRun(PayrollRun payrollRun) { this.payrollRun = payrollRun; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public int getPayMonth() { return payMonth; }
    public void setPayMonth(int payMonth) { this.payMonth = payMonth; }
    public int getPayYear() { return payYear; }
    public void setPayYear(int payYear) { this.payYear = payYear; }
    public String getEmpCodeSnapshot() { return empCodeSnapshot; }
    public void setEmpCodeSnapshot(String empCodeSnapshot) { this.empCodeSnapshot = empCodeSnapshot; }
    public String getEmpNameSnapshot() { return empNameSnapshot; }
    public void setEmpNameSnapshot(String empNameSnapshot) { this.empNameSnapshot = empNameSnapshot; }
    public String getDeptNameSnapshot() { return deptNameSnapshot; }
    public void setDeptNameSnapshot(String deptNameSnapshot) { this.deptNameSnapshot = deptNameSnapshot; }
    public String getDesigTitleSnapshot() { return desigTitleSnapshot; }
    public void setDesigTitleSnapshot(String desigTitleSnapshot) { this.desigTitleSnapshot = desigTitleSnapshot; }
    public BigDecimal getBasicPay() { return basicPay; }
    public void setBasicPay(BigDecimal basicPay) { this.basicPay = basicPay; }
    public BigDecimal getHra() { return hra; }
    public void setHra(BigDecimal hra) { this.hra = hra; }
    public BigDecimal getDa() { return da; }
    public void setDa(BigDecimal da) { this.da = da; }
    public BigDecimal getAllowances() { return allowances; }
    public void setAllowances(BigDecimal allowances) { this.allowances = allowances; }
    public BigDecimal getGrossPay() { return grossPay; }
    public void setGrossPay(BigDecimal grossPay) { this.grossPay = grossPay; }
    public BigDecimal getWorkingDays() { return workingDays; }
    public void setWorkingDays(BigDecimal workingDays) { this.workingDays = workingDays; }
    public BigDecimal getPresentDays() { return presentDays; }
    public void setPresentDays(BigDecimal presentDays) { this.presentDays = presentDays; }
    public BigDecimal getUnpaidLeaveDays() { return unpaidLeaveDays; }
    public void setUnpaidLeaveDays(BigDecimal unpaidLeaveDays) { this.unpaidLeaveDays = unpaidLeaveDays; }
    public BigDecimal getLopAmount() { return lopAmount; }
    public void setLopAmount(BigDecimal lopAmount) { this.lopAmount = lopAmount; }
    public BigDecimal getPfWageUsed() { return pfWageUsed; }
    public void setPfWageUsed(BigDecimal pfWageUsed) { this.pfWageUsed = pfWageUsed; }
    public BigDecimal getEmployeePf() { return employeePf; }
    public void setEmployeePf(BigDecimal employeePf) { this.employeePf = employeePf; }
    public BigDecimal getEmployeeEsi() { return employeeEsi; }
    public void setEmployeeEsi(BigDecimal employeeEsi) { this.employeeEsi = employeeEsi; }
    public BigDecimal getProfessionalTax() { return professionalTax; }
    public void setProfessionalTax(BigDecimal professionalTax) { this.professionalTax = professionalTax; }
    public BigDecimal getTds() { return tds; }
    public void setTds(BigDecimal tds) { this.tds = tds; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal totalDeductions) { this.totalDeductions = totalDeductions; }
    public BigDecimal getEmployerPf() { return employerPf; }
    public void setEmployerPf(BigDecimal employerPf) { this.employerPf = employerPf; }
    public BigDecimal getEmployerEsi() { return employerEsi; }
    public void setEmployerEsi(BigDecimal employerEsi) { this.employerEsi = employerEsi; }
    public BigDecimal getNetPay() { return netPay; }
    public void setNetPay(BigDecimal netPay) { this.netPay = netPay; }
    public String getRuleSnapshotJson() { return ruleSnapshotJson; }
    public void setRuleSnapshotJson(String ruleSnapshotJson) { this.ruleSnapshotJson = ruleSnapshotJson; }
    public boolean isFinalized() { return finalized; }
    public void setFinalized(boolean finalized) { this.finalized = finalized; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
