package com.payroll.dto.payroll;

import com.payroll.entity.PayrollRun;
import com.payroll.entity.PayrollRunStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PayrollRunDto {

    private Long id;
    private int payMonth;
    private int payYear;
    private PayrollRunStatus status;
    private int totalEmployees;
    private BigDecimal totalGross;
    private BigDecimal totalDeductions;
    private BigDecimal totalNet;
    private BigDecimal totalEmployerContrib;
    private String runByUsername;
    private LocalDateTime runAt;
    private String finalizedByUsername;
    private LocalDateTime finalizedAt;
    private List<PayslipDto> payslips;

    public static PayrollRunDto from(PayrollRun run, List<PayslipDto> payslips) {
        PayrollRunDto dto = new PayrollRunDto();
        dto.id = run.getId();
        dto.payMonth = run.getPayMonth();
        dto.payYear = run.getPayYear();
        dto.status = run.getStatus();
        dto.totalEmployees = run.getTotalEmployees();
        dto.totalGross = run.getTotalGross();
        dto.totalDeductions = run.getTotalDeductions();
        dto.totalNet = run.getTotalNet();
        dto.totalEmployerContrib = run.getTotalEmployerContrib();
        dto.runByUsername = run.getRunBy() != null ? run.getRunBy().getUsername() : null;
        dto.runAt = run.getRunAt();
        dto.finalizedByUsername = run.getFinalizedBy() != null ? run.getFinalizedBy().getUsername() : null;
        dto.finalizedAt = run.getFinalizedAt();
        dto.payslips = payslips;
        return dto;
    }

    public Long getId() { return id; }
    public int getPayMonth() { return payMonth; }
    public int getPayYear() { return payYear; }
    public PayrollRunStatus getStatus() { return status; }
    public int getTotalEmployees() { return totalEmployees; }
    public BigDecimal getTotalGross() { return totalGross; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public BigDecimal getTotalNet() { return totalNet; }
    public BigDecimal getTotalEmployerContrib() { return totalEmployerContrib; }
    public String getRunByUsername() { return runByUsername; }
    public LocalDateTime getRunAt() { return runAt; }
    public String getFinalizedByUsername() { return finalizedByUsername; }
    public LocalDateTime getFinalizedAt() { return finalizedAt; }
    public List<PayslipDto> getPayslips() { return payslips; }
}
