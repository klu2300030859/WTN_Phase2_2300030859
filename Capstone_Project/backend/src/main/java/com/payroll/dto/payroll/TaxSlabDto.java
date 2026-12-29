package com.payroll.dto.payroll;

import com.payroll.entity.TaxRateType;
import com.payroll.entity.TaxSlab;
import com.payroll.entity.TaxType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class TaxSlabDto {

    private Long id;

    @NotNull(message = "Tax type is required")
    private TaxType taxType;

    @NotNull(message = "Minimum amount is required")
    @DecimalMin("0.00")
    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    @NotNull(message = "Rate type is required")
    private TaxRateType rateType;

    @NotNull(message = "Rate value is required")
    @DecimalMin("0.00")
    private BigDecimal rateValue;

    private int sortOrder = 1;
    private boolean active = true;

    public static TaxSlabDto from(TaxSlab s) {
        TaxSlabDto dto = new TaxSlabDto();
        dto.id = s.getId();
        dto.taxType = s.getTaxType();
        dto.minAmount = s.getMinAmount();
        dto.maxAmount = s.getMaxAmount();
        dto.rateType = s.getRateType();
        dto.rateValue = s.getRateValue();
        dto.sortOrder = s.getSortOrder();
        dto.active = s.isActive();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public TaxType getTaxType() { return taxType; }
    public void setTaxType(TaxType taxType) { this.taxType = taxType; }
    public BigDecimal getMinAmount() { return minAmount; }
    public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }
    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }
    public TaxRateType getRateType() { return rateType; }
    public void setRateType(TaxRateType rateType) { this.rateType = rateType; }
    public BigDecimal getRateValue() { return rateValue; }
    public void setRateValue(BigDecimal rateValue) { this.rateValue = rateValue; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
