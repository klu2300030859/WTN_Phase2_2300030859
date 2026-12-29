package com.payroll.dto.leave;

import com.payroll.entity.LeaveType;

import java.math.BigDecimal;

public class LeaveTypeDto {

    private Long id;
    private String code;
    private String name;
    private boolean paid;
    private BigDecimal defaultAnnualQuota;

    public static LeaveTypeDto from(LeaveType lt) {
        LeaveTypeDto dto = new LeaveTypeDto();
        dto.id = lt.getId();
        dto.code = lt.getCode();
        dto.name = lt.getName();
        dto.paid = lt.isPaid();
        dto.defaultAnnualQuota = lt.getDefaultAnnualQuota();
        return dto;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isPaid() { return paid; }
    public BigDecimal getDefaultAnnualQuota() { return defaultAnnualQuota; }
}
