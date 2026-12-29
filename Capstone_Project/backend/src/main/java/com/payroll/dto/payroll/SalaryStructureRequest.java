package com.payroll.dto.payroll;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SalaryStructureRequest {

    @NotNull(message = "Basic pay is required")
    @DecimalMin(value = "0.01", message = "Basic pay must be greater than zero")
    private BigDecimal basicPay;

    @NotNull(message = "HRA is required")
    @DecimalMin(value = "0.00", message = "HRA cannot be negative")
    private BigDecimal hra;

    @NotNull(message = "DA is required")
    @DecimalMin(value = "0.00", message = "DA cannot be negative")
    private BigDecimal da;

    @NotNull(message = "Allowances are required")
    @DecimalMin(value = "0.00", message = "Allowances cannot be negative")
    private BigDecimal allowances;

    @NotNull(message = "Effective date is required")
    private LocalDate effectiveFrom;

    public BigDecimal getBasicPay() { return basicPay; }
    public void setBasicPay(BigDecimal basicPay) { this.basicPay = basicPay; }
    public BigDecimal getHra() { return hra; }
    public void setHra(BigDecimal hra) { this.hra = hra; }
    public BigDecimal getDa() { return da; }
    public void setDa(BigDecimal da) { this.da = da; }
    public BigDecimal getAllowances() { return allowances; }
    public void setAllowances(BigDecimal allowances) { this.allowances = allowances; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
}
