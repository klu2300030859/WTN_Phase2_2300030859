package com.payroll.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public class OrgDashboardDto {

    private long activeHeadcount;
    private long activeDepartments;
    private long pendingLeaves;
    private String latestPayrollPeriod;
    private BigDecimal latestGross;
    private BigDecimal latestNet;
    private BigDecimal latestEmployerContrib;
    private BigDecimal latestTotalPayrollCost;
    private List<DepartmentCount> departmentSplit;
    private List<PayrollTrendPoint> payrollTrend;

    public record DepartmentCount(String department, long count) {}

    public record PayrollTrendPoint(
            String label,
            BigDecimal gross,
            BigDecimal net,
            BigDecimal employerContrib,
            BigDecimal totalCost
    ) {}

    public long getActiveHeadcount() { return activeHeadcount; }
    public void setActiveHeadcount(long activeHeadcount) { this.activeHeadcount = activeHeadcount; }
    public long getActiveDepartments() { return activeDepartments; }
    public void setActiveDepartments(long activeDepartments) { this.activeDepartments = activeDepartments; }
    public long getPendingLeaves() { return pendingLeaves; }
    public void setPendingLeaves(long pendingLeaves) { this.pendingLeaves = pendingLeaves; }
    public String getLatestPayrollPeriod() { return latestPayrollPeriod; }
    public void setLatestPayrollPeriod(String latestPayrollPeriod) { this.latestPayrollPeriod = latestPayrollPeriod; }
    public BigDecimal getLatestGross() { return latestGross; }
    public void setLatestGross(BigDecimal latestGross) { this.latestGross = latestGross; }
    public BigDecimal getLatestNet() { return latestNet; }
    public void setLatestNet(BigDecimal latestNet) { this.latestNet = latestNet; }
    public BigDecimal getLatestEmployerContrib() { return latestEmployerContrib; }
    public void setLatestEmployerContrib(BigDecimal latestEmployerContrib) { this.latestEmployerContrib = latestEmployerContrib; }
    public BigDecimal getLatestTotalPayrollCost() { return latestTotalPayrollCost; }
    public void setLatestTotalPayrollCost(BigDecimal latestTotalPayrollCost) { this.latestTotalPayrollCost = latestTotalPayrollCost; }
    public List<DepartmentCount> getDepartmentSplit() { return departmentSplit; }
    public void setDepartmentSplit(List<DepartmentCount> departmentSplit) { this.departmentSplit = departmentSplit; }
    public List<PayrollTrendPoint> getPayrollTrend() { return payrollTrend; }
    public void setPayrollTrend(List<PayrollTrendPoint> payrollTrend) { this.payrollTrend = payrollTrend; }
}
