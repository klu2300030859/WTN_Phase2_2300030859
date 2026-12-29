package com.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tax_slabs")
public class TaxSlab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tax_type", nullable = false, length = 10)
    private TaxType taxType;

    @Column(name = "min_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", precision = 12, scale = 2)
    private BigDecimal maxAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "rate_type", nullable = false, length = 10)
    private TaxRateType rateType;

    @Column(name = "rate_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal rateValue;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 1;

    @Column(nullable = false)
    private boolean active = true;

    public TaxSlab() {
    }

    public TaxSlab(TaxType taxType, BigDecimal minAmount, BigDecimal maxAmount,
                   TaxRateType rateType, BigDecimal rateValue, int sortOrder) {
        this.taxType = taxType;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.rateType = rateType;
        this.rateValue = rateValue;
        this.sortOrder = sortOrder;
        this.active = true;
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
