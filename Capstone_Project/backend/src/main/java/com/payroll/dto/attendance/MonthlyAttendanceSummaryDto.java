package com.payroll.dto.attendance;

import java.math.BigDecimal;

public class MonthlyAttendanceSummaryDto {

    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private int year;
    private int month;
    private int totalMarkedDays;
    private int presentDays;
    private int halfDays;
    private int absentDays;
    private int leaveDays;
    private int holidayDays;
    private BigDecimal effectivePresentDays;

    public MonthlyAttendanceSummaryDto() {
    }

    public MonthlyAttendanceSummaryDto(Long employeeId, String employeeCode, String employeeName,
                                       String departmentName, int year, int month,
                                       int totalMarkedDays, int presentDays, int halfDays,
                                       int absentDays, int leaveDays, int holidayDays,
                                       BigDecimal effectivePresentDays) {
        this.employeeId = employeeId;
        this.employeeCode = employeeCode;
        this.employeeName = employeeName;
        this.departmentName = departmentName;
        this.year = year;
        this.month = month;
        this.totalMarkedDays = totalMarkedDays;
        this.presentDays = presentDays;
        this.halfDays = halfDays;
        this.absentDays = absentDays;
        this.leaveDays = leaveDays;
        this.holidayDays = holidayDays;
        this.effectivePresentDays = effectivePresentDays;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public int getTotalMarkedDays() {
        return totalMarkedDays;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public int getHalfDays() {
        return halfDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    public int getLeaveDays() {
        return leaveDays;
    }

    public int getHolidayDays() {
        return holidayDays;
    }

    public BigDecimal getEffectivePresentDays() {
        return effectivePresentDays;
    }
}
