package com.payroll.dto.payroll;

import com.payroll.entity.Payslip;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayslipDto {

    private Long id;
    private Long payrollRunId;
    private Long employeeId;
    private int payMonth;
    private int payYear;
    private String empCode;
    private String empName;
    private String departmentName;
    private String designationTitle;
    private BigDecimal basicPay;
    private BigDecimal hra;
    private BigDecimal da;
    private BigDecimal allowances;
    private BigDecimal grossPay;
    private BigDecimal workingDays;
    private BigDecimal presentDays;
    private BigDecimal unpaidLeaveDays;
    private BigDecimal lopAmount;
    private BigDecimal pfWageUsed;
    private BigDecimal employeePf;
    private BigDecimal employeeEsi;
    private BigDecimal professionalTax;
    private BigDecimal tds;
    private BigDecimal totalDeductions;
    private BigDecimal employerPf;
    private BigDecimal employerEsi;
    private BigDecimal totalEmployerContributions;
    private BigDecimal netPay;
    private String ruleSnapshotJson;
    private boolean finalized;
    private LocalDateTime createdAt;

    public static PayslipDto from(Payslip p) {
        PayslipDto dto = new PayslipDto();
        dto.id = p.getId();
        dto.payrollRunId = p.getPayrollRun().getId();
        dto.employeeId = p.getEmployee().getId();
        dto.payMonth = p.getPayMonth();
        dto.payYear = p.getPayYear();
        dto.empCode = p.getEmpCodeSnapshot();
        dto.empName = p.getEmpNameSnapshot();
        dto.departmentName = p.getDeptNameSnapshot();
        dto.designationTitle = p.getDesigTitleSnapshot();
        dto.basicPay = p.getBasicPay();
        dto.hra = p.getHra();
        dto.da = p.getDa();
        dto.allowances = p.getAllowances();
        dto.grossPay = p.getGrossPay();
        dto.workingDays = p.getWorkingDays();
        dto.presentDays = p.getPresentDays();
        dto.unpaidLeaveDays = p.getUnpaidLeaveDays();
        dto.lopAmount = p.getLopAmount();
        dto.pfWageUsed = p.getPfWageUsed();
        dto.employeePf = p.getEmployeePf();
        dto.employeeEsi = p.getEmployeeEsi();
        dto.professionalTax = p.getProfessionalTax();
        dto.tds = p.getTds();
        dto.totalDeductions = p.getTotalDeductions();
        dto.employerPf = p.getEmployerPf();
        dto.employerEsi = p.getEmployerEsi();
        dto.totalEmployerContributions = p.getTotalEmployerContributions();
        dto.netPay = p.getNetPay();
        dto.ruleSnapshotJson = p.getRuleSnapshotJson();
        dto.finalized = p.isFinalized();
        dto.createdAt = p.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getPayrollRunId() { return payrollRunId; }
    public Long getEmployeeId() { return employeeId; }
    public int getPayMonth() { return payMonth; }
    public int getPayYear() { return payYear; }
    public String getEmpCode() { return empCode; }
    public String getEmpName() { return empName; }
    public String getDepartmentName() { return departmentName; }
    public String getDesignationTitle() { return designationTitle; }
    public BigDecimal getBasicPay() { return basicPay; }
    public BigDecimal getHra() { return hra; }
    public BigDecimal getDa() { return da; }
    public BigDecimal getAllowances() { return allowances; }
    public BigDecimal getGrossPay() { return grossPay; }
    public BigDecimal getWorkingDays() { return workingDays; }
    public BigDecimal getPresentDays() { return presentDays; }
    public BigDecimal getUnpaidLeaveDays() { return unpaidLeaveDays; }
    public BigDecimal getLopAmount() { return lopAmount; }
    public BigDecimal getPfWageUsed() { return pfWageUsed; }
    public BigDecimal getEmployeePf() { return employeePf; }
    public BigDecimal getEmployeeEsi() { return employeeEsi; }
    public BigDecimal getProfessionalTax() { return professionalTax; }
    public BigDecimal getTds() { return tds; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public BigDecimal getEmployerPf() { return employerPf; }
    public BigDecimal getEmployerEsi() { return employerEsi; }
    public BigDecimal getTotalEmployerContributions() { return totalEmployerContributions; }
    public BigDecimal getNetPay() { return netPay; }
    public String getRuleSnapshotJson() { return ruleSnapshotJson; }
    public boolean isFinalized() { return finalized; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
