package com.payroll.controller;

import com.payroll.dto.payroll.SalaryStructureDto;
import com.payroll.dto.payroll.SalaryStructureRequest;
import com.payroll.service.SalaryStructureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll/salaries")
@Tag(name = "Salary Structures", description = "Employee salary component setup (HR write, Admin read)")
public class SalaryStructureController {

    private final SalaryStructureService salaryService;

    public SalaryStructureController(SalaryStructureService salaryService) {
        this.salaryService = salaryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List salary structures for all active employees")
    public ResponseEntity<List<SalaryStructureDto>> listAll() {
        return ResponseEntity.ok(salaryService.listAllActive());
    }

    @PutMapping("/{employeeId}")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Set or update an employee's salary structure (HR only)")
    public ResponseEntity<SalaryStructureDto> upsert(@PathVariable Long employeeId,
                                                     @Valid @RequestBody SalaryStructureRequest request) {
        return ResponseEntity.ok(salaryService.upsertSalary(employeeId, request));
    }
}
