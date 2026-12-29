package com.payroll.service;

import com.payroll.common.CsvUtil;
import com.payroll.dto.employee.EmployeeDto;
import com.payroll.dto.payroll.PayslipDto;
import com.payroll.entity.Employee;
import com.payroll.repository.EmployeeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportService {

    private final EmployeeRepository employeeRepository;
    private final PayslipService payslipService;

    public ReportService(EmployeeRepository employeeRepository, PayslipService payslipService) {
        this.employeeRepository = employeeRepository;
        this.payslipService = payslipService;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getEmployeeReportData() {
        List<Employee> employees = employeeRepository.findAll(Sort.by(Sort.Direction.ASC, "employeeCode"));
        return employees.stream().map(EmployeeDto::from).toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportEmployeesCsv() {
        List<String> headers = List.of(
                "Employee Code", "Full Name", "Email", "Phone",
                "Department", "Designation", "Date of Joining", "Status", "Bank Name", "Account Last 4"
        );
        List<List<Object>> rows = getEmployeeReportData().stream()
                .map(e -> List.<Object>of(
                        e.getEmployeeCode(),
                        e.getFullName(),
                        e.getEmail(),
                        safe(e.getPhone()),
                        e.getDepartmentName(),
                        e.getDesignationTitle(),
                        e.getDateOfJoining(),
                        e.getStatus(),
                        safe(e.getBankName()),
                        safe(e.getBankAccountLast4())
                ))
                .toList();
        return CsvUtil.buildCsv(headers, rows);
    }

    @Transactional(readOnly = true)
    public List<PayslipDto> getPayrollSummaryData(Integer year, Integer month) {
        return payslipService.listAllFinalized(year, month);
    }

    @Transactional(readOnly = true)
    public byte[] exportPayrollSummaryCsv(Integer year, Integer month) {
        List<String> headers = List.of(
                "Year", "Month", "Employee Code", "Employee Name", "Department", "Designation",
                "Basic Pay", "HRA", "DA", "Allowances", "Gross Pay",
                "Unpaid Leave Days", "LOP Amount", "PF (Employee)", "ESI (Employee)",
                "Professional Tax", "TDS", "Total Deductions", "Net Pay",
                "PF (Employer)", "ESI (Employer)", "Total Employer Contribution"
        );
        List<List<Object>> rows = getPayrollSummaryData(year, month).stream()
                .map(p -> List.<Object>of(
                        p.getPayYear(),
                        p.getPayMonth(),
                        p.getEmpCode(),
                        p.getEmpName(),
                        p.getDepartmentName(),
                        p.getDesignationTitle(),
                        p.getBasicPay(),
                        p.getHra(),
                        p.getDa(),
                        p.getAllowances(),
                        p.getGrossPay(),
                        p.getUnpaidLeaveDays(),
                        p.getLopAmount(),
                        p.getEmployeePf(),
                        p.getEmployeeEsi(),
                        p.getProfessionalTax(),
                        p.getTds(),
                        p.getTotalDeductions(),
                        p.getNetPay(),
                        p.getEmployerPf(),
                        p.getEmployerEsi(),
                        p.getTotalEmployerContributions()
                ))
                .toList();
        return CsvUtil.buildCsv(headers, rows);
    }

    private String safe(String value) {
        return value != null ? value : "";
    }
}
