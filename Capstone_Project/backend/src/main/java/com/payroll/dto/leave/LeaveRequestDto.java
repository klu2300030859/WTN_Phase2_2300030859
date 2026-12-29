package com.payroll.dto.leave;

import com.payroll.entity.LeaveRequest;
import com.payroll.entity.LeaveStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class LeaveRequestDto {

    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private boolean paid;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalDays;
    private String reason;
    private LeaveStatus status;
    private String reviewedByUsername;
    private LocalDateTime reviewedAt;
    private String reviewerComment;
    private LocalDateTime createdAt;

    public static LeaveRequestDto from(LeaveRequest lr) {
        LeaveRequestDto dto = new LeaveRequestDto();
        dto.id = lr.getId();
        dto.employeeId = lr.getEmployee().getId();
        dto.employeeCode = lr.getEmployee().getEmployeeCode();
        dto.employeeName = lr.getEmployee().getFullName();
        dto.departmentName = lr.getEmployee().getDepartment().getName();
        dto.leaveTypeId = lr.getLeaveType().getId();
        dto.leaveTypeCode = lr.getLeaveType().getCode();
        dto.leaveTypeName = lr.getLeaveType().getName();
        dto.paid = lr.getLeaveType().isPaid();
        dto.startDate = lr.getStartDate();
        dto.endDate = lr.getEndDate();
        dto.totalDays = lr.getTotalDays();
        dto.reason = lr.getReason();
        dto.status = lr.getStatus();
        dto.reviewedByUsername = lr.getReviewedBy() != null ? lr.getReviewedBy().getUsername() : null;
        dto.reviewedAt = lr.getReviewedAt();
        dto.reviewerComment = lr.getReviewerComment();
        dto.createdAt = lr.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeCode() { return employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public String getDepartmentName() { return departmentName; }
    public Long getLeaveTypeId() { return leaveTypeId; }
    public String getLeaveTypeCode() { return leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public boolean isPaid() { return paid; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getTotalDays() { return totalDays; }
    public String getReason() { return reason; }
    public LeaveStatus getStatus() { return status; }
    public String getReviewedByUsername() { return reviewedByUsername; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public String getReviewerComment() { return reviewerComment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
