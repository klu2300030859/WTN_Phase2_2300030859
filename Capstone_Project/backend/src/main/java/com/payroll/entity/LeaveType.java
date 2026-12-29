package com.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "leave_types")
public class LeaveType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 15)
    private String code;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "is_paid", nullable = false)
    private boolean paid = true;

    @Column(name = "default_annual_quota", nullable = false, precision = 5, scale = 1)
    private BigDecimal defaultAnnualQuota = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public LeaveType() {
    }

    public LeaveType(String code, String name, boolean paid, BigDecimal defaultAnnualQuota) {
        this.code = code;
        this.name = name;
        this.paid = paid;
        this.defaultAnnualQuota = defaultAnnualQuota;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isPaid() {
        return paid;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public BigDecimal getDefaultAnnualQuota() {
        return defaultAnnualQuota;
    }

    public void setDefaultAnnualQuota(BigDecimal defaultAnnualQuota) {
        this.defaultAnnualQuota = defaultAnnualQuota;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
