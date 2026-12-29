package com.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_settings")
public class PayrollSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(name = "pf_employee_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal pfEmployeePercent = new BigDecimal("12.00");

    @Column(name = "pf_employer_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal pfEmployerPercent = new BigDecimal("12.00");

    @Column(name = "pf_wage_ceiling", nullable = false, precision = 12, scale = 2)
    private BigDecimal pfWageCeiling = new BigDecimal("15000.00");

    @Column(name = "esi_employee_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal esiEmployeePercent = new BigDecimal("0.75");

    @Column(name = "esi_employer_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal esiEmployerPercent = new BigDecimal("3.25");

    @Column(name = "esi_gross_ceiling", nullable = false, precision = 12, scale = 2)
    private BigDecimal esiGrossCeiling = new BigDecimal("21000.00");

    @Column(name = "standard_deduction_annual", nullable = false, precision = 12, scale = 2)
    private BigDecimal standardDeductionAnnual = new BigDecimal("50000.00");

    @Column(name = "working_days_basis", nullable = false)
    private int workingDaysBasis = 0; // 0 = calendar days in month, >0 = fixed working days

    @Column(name = "tds_enabled", nullable = false)
    private boolean tdsEnabled = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public PayrollSettings() {
    }

    @PrePersist
    @PreUpdate
    protected void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getPfEmployeePercent() { return pfEmployeePercent; }
    public void setPfEmployeePercent(BigDecimal pfEmployeePercent) { this.pfEmployeePercent = pfEmployeePercent; }
    public BigDecimal getPfEmployerPercent() { return pfEmployerPercent; }
    public void setPfEmployerPercent(BigDecimal pfEmployerPercent) { this.pfEmployerPercent = pfEmployerPercent; }
    public BigDecimal getPfWageCeiling() { return pfWageCeiling; }
    public void setPfWageCeiling(BigDecimal pfWageCeiling) { this.pfWageCeiling = pfWageCeiling; }
    public BigDecimal getEsiEmployeePercent() { return esiEmployeePercent; }
    public void setEsiEmployeePercent(BigDecimal esiEmployeePercent) { this.esiEmployeePercent = esiEmployeePercent; }
    public BigDecimal getEsiEmployerPercent() { return esiEmployerPercent; }
    public void setEsiEmployerPercent(BigDecimal esiEmployerPercent) { this.esiEmployerPercent = esiEmployerPercent; }
    public BigDecimal getEsiGrossCeiling() { return esiGrossCeiling; }
    public void setEsiGrossCeiling(BigDecimal esiGrossCeiling) { this.esiGrossCeiling = esiGrossCeiling; }
    public BigDecimal getStandardDeductionAnnual() { return standardDeductionAnnual; }
    public void setStandardDeductionAnnual(BigDecimal standardDeductionAnnual) { this.standardDeductionAnnual = standardDeductionAnnual; }
    public int getWorkingDaysBasis() { return workingDaysBasis; }
    public void setWorkingDaysBasis(int workingDaysBasis) { this.workingDaysBasis = workingDaysBasis; }
    public boolean isTdsEnabled() { return tdsEnabled; }
    public void setTdsEnabled(boolean tdsEnabled) { this.tdsEnabled = tdsEnabled; }
    public User getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(User updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
