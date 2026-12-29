package com.payroll.controller;

import com.payroll.dto.employee.EmployeeDto;
import com.payroll.dto.payroll.PayslipDto;
import com.payroll.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
@Tag(name = "Reports", description = "Employee list and payroll summary reports exportable as CSV")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/employees")
    @Operation(summary = "Preview employee list report data")
    public ResponseEntity<List<EmployeeDto>> employeeReport() {
        return ResponseEntity.ok(reportService.getEmployeeReportData());
    }

    @GetMapping("/employees/csv")
    @Operation(summary = "Export employee list report as CSV")
    public ResponseEntity<byte[]> employeeReportCsv() {
        return csvResponse("employees-report.csv", reportService.exportEmployeesCsv());
    }

    @GetMapping("/payroll")
    @Operation(summary = "Preview finalized payroll summary report data")
    public ResponseEntity<List<PayslipDto>> payrollReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return ResponseEntity.ok(reportService.getPayrollSummaryData(year, month));
    }

    @GetMapping("/payroll/csv")
    @Operation(summary = "Export finalized payroll summary report as CSV")
    public ResponseEntity<byte[]> payrollReportCsv(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        String filename = (year != null && month != null)
                ? String.format("payroll-summary-%d-%02d.csv", year, month)
                : "payroll-summary-all.csv";
        return csvResponse(filename, reportService.exportPayrollSummaryCsv(year, month));
    }

    private ResponseEntity<byte[]> csvResponse(String filename, byte[] bytes) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
