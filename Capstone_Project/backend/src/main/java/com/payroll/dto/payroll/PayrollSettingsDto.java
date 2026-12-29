package com.payroll.dto.payroll;

import com.payroll.entity.PayrollSettings;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayrollSettingsDto {

    @NotNull @DecimalMin("0.00") @DecimalMax("50.00")
    private BigDecimal pfEmployeePercent;

    @NotNull @DecimalMin("0.00") @DecimalMax("50.00")
    private BigDecimal pfEmployerPercent;

    @NotNull @DecimalMin("0.00")
    private BigDecimal pfWageCeiling;

    @NotNull @DecimalMin("0.00") @DecimalMax("20.00")
    private BigDecimal esiEmployeePercent;

    @NotNull @DecimalMin("0.00") @DecimalMax("20.00")
    private BigDecimal esiEmployerPercent;

    @NotNull @DecimalMin("0.00")
    private BigDecimal esiGrossCeiling;

    @NotNull @DecimalMin("0.00")
    private BigDecimal standardDeductionAnnual;

    @Min(0) @Max(31)
    private int workingDaysBasis;

    private boolean tdsEnabled;
    private LocalDateTime updatedAt;
    private String updatedByUsername;

    public static PayrollSettingsDto from(PayrollSettings ps) {
        PayrollSettingsDto dto = new PayrollSettingsDto();
        dto.pfEmployeePercent = ps.getPfEmployeePercent();
        dto.pfEmployerPercent = ps.getPfEmployerPercent();
        dto.pfWageCeiling = ps.getPfWageCeiling();
        dto.esiEmployeePercent = ps.getEsiEmployeePercent();
        dto.esiEmployerPercent = ps.getEsiEmployerPercent();
        dto.esiGrossCeiling = ps.getEsiGrossCeiling();
        dto.standardDeductionAnnual = ps.getStandardDeductionAnnual();
        dto.workingDaysBasis = ps.getWorkingDaysBasis();
        dto.tdsEnabled = ps.isTdsEnabled();
        dto.updatedAt = ps.getUpdatedAt();
        dto.updatedByUsername = ps.getUpdatedBy() != null ? ps.getUpdatedBy().getUsername() : null;
        return dto;
    }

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
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getUpdatedByUsername() { return updatedByUsername; }
    public void setUpdatedByUsername(String updatedByUsername) { this.updatedByUsername = updatedByUsername; }
}
