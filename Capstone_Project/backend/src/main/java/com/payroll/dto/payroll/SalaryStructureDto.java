package com.payroll.dto.payroll;

import com.payroll.entity.Employee;
import com.payroll.entity.SalaryStructure;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SalaryStructureDto {

    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private String designationTitle;
    private boolean configured;
    private BigDecimal basicPay;
    private BigDecimal hra;
    private BigDecimal da;
    private BigDecimal allowances;
    private BigDecimal grossPay;
    private LocalDate effectiveFrom;

    public static SalaryStructureDto from(Employee emp, SalaryStructure ss) {
        SalaryStructureDto dto = new SalaryStructureDto();
        dto.employeeId = emp.getId();
        dto.employeeCode = emp.getEmployeeCode();
        dto.employeeName = emp.getFullName();
        dto.departmentName = emp.getDepartment().getName();
        dto.designationTitle = emp.getDesignation().getTitle();
        if (ss != null) {
            dto.configured = true;
            dto.basicPay = ss.getBasicPay();
            dto.hra = ss.getHra();
            dto.da = ss.getDa();
            dto.allowances = ss.getAllowances();
            dto.grossPay = ss.getGrossPay();
            dto.effectiveFrom = ss.getEffectiveFrom();
        } else {
            dto.configured = false;
            dto.basicPay = BigDecimal.ZERO;
            dto.hra = BigDecimal.ZERO;
            dto.da = BigDecimal.ZERO;
            dto.allowances = BigDecimal.ZERO;
            dto.grossPay = BigDecimal.ZERO;
        }
        return dto;
    }

    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeCode() { return employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public String getDepartmentName() { return departmentName; }
    public String getDesignationTitle() { return designationTitle; }
    public boolean isConfigured() { return configured; }
    public BigDecimal getBasicPay() { return basicPay; }
    public BigDecimal getHra() { return hra; }
    public BigDecimal getDa() { return da; }
    public BigDecimal getAllowances() { return allowances; }
    public BigDecimal getGrossPay() { return grossPay; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
}
