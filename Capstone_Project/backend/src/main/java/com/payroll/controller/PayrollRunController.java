package com.payroll.controller;

import com.payroll.dto.payroll.PayrollRunDto;
import com.payroll.dto.payroll.RunPayrollRequest;
import com.payroll.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll/runs")
@Tag(name = "Payroll Runs", description = "Generate, inspect, finalize, and discard monthly payroll runs")
public class PayrollRunController {

    private final PayrollService payrollService;

    public PayrollRunController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List all monthly payroll runs")
    public ResponseEntity<List<PayrollRunDto>> listRuns() {
        return ResponseEntity.ok(payrollService.listRuns());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Get payroll run summary and employee payslip breakdown")
    public ResponseEntity<PayrollRunDto> getRun(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.getRunDetails(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Generate a draft payroll run for a month/year (HR only, blocks duplicates)")
    public ResponseEntity<PayrollRunDto> generate(@Valid @RequestBody RunPayrollRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(payrollService.generateDraftRun(request.getYear(), request.getMonth()));
    }

    @PostMapping("/{id}/finalize")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Finalize and lock a draft payroll run (HR only, immutable afterwards)")
    public ResponseEntity<PayrollRunDto> finalizeRun(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.finalizeRun(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Delete a DRAFT payroll run so it can be recalculated (HR only)")
    public ResponseEntity<Void> deleteDraft(@PathVariable Long id) {
        payrollService.deleteDraftRun(id);
        return ResponseEntity.noContent().build();
    }
}
