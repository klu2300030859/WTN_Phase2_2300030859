package com.payroll.dto.dashboard;

import com.payroll.dto.leave.LeaveBalanceDto;

import java.math.BigDecimal;
import java.util.List;

public class EmployeeDashboardDto {

    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private String designationTitle;
    private BigDecimal effectivePresentThisMonth;
    private BigDecimal availablePaidLeaves;
    private long pendingLeaves;
    private BigDecimal latestNetPay;
    private String latestPayPeriod;
    private List<LeaveBalanceDto> leaveBalances;

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDesignationTitle() { return designationTitle; }
    public void setDesignationTitle(String designationTitle) { this.designationTitle = designationTitle; }
    public BigDecimal getEffectivePresentThisMonth() { return effectivePresentThisMonth; }
    public void setEffectivePresentThisMonth(BigDecimal effectivePresentThisMonth) { this.effectivePresentThisMonth = effectivePresentThisMonth; }
    public BigDecimal getAvailablePaidLeaves() { return availablePaidLeaves; }
    public void setAvailablePaidLeaves(BigDecimal availablePaidLeaves) { this.availablePaidLeaves = availablePaidLeaves; }
    public long getPendingLeaves() { return pendingLeaves; }
    public void setPendingLeaves(long pendingLeaves) { this.pendingLeaves = pendingLeaves; }
    public BigDecimal getLatestNetPay() { return latestNetPay; }
    public void setLatestNetPay(BigDecimal latestNetPay) { this.latestNetPay = latestNetPay; }
    public String getLatestPayPeriod() { return latestPayPeriod; }
    public void setLatestPayPeriod(String latestPayPeriod) { this.latestPayPeriod = latestPayPeriod; }
    public List<LeaveBalanceDto> getLeaveBalances() { return leaveBalances; }
    public void setLeaveBalances(List<LeaveBalanceDto> leaveBalances) { this.leaveBalances = leaveBalances; }
}
