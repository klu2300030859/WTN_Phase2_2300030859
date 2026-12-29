package com.payroll.dto.leave;

import com.payroll.entity.LeaveBalance;

import java.math.BigDecimal;

public class LeaveBalanceDto {

    private Long id;
    private Long employeeId;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private boolean paid;
    private int leaveYear;
    private BigDecimal allocatedDays;
    private BigDecimal usedDays;
    private BigDecimal availableDays;

    public static LeaveBalanceDto from(LeaveBalance lb) {
        LeaveBalanceDto dto = new LeaveBalanceDto();
        dto.id = lb.getId();
        dto.employeeId = lb.getEmployee().getId();
        dto.leaveTypeId = lb.getLeaveType().getId();
        dto.leaveTypeCode = lb.getLeaveType().getCode();
        dto.leaveTypeName = lb.getLeaveType().getName();
        dto.paid = lb.getLeaveType().isPaid();
        dto.leaveYear = lb.getLeaveYear();
        dto.allocatedDays = lb.getAllocatedDays();
        dto.usedDays = lb.getUsedDays();
        dto.availableDays = lb.getLeaveType().isPaid() ? lb.getAvailableDays() : null;
        return dto;
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public Long getLeaveTypeId() { return leaveTypeId; }
    public String getLeaveTypeCode() { return leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public boolean isPaid() { return paid; }
    public int getLeaveYear() { return leaveYear; }
    public BigDecimal getAllocatedDays() { return allocatedDays; }
    public BigDecimal getUsedDays() { return usedDays; }
    public BigDecimal getAvailableDays() { return availableDays; }
}
