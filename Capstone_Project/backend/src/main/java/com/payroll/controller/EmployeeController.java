package com.payroll.controller;

import com.payroll.common.PageResponse;
import com.payroll.dto.employee.EmployeeDto;
import com.payroll.dto.employee.EmployeeRequest;
import com.payroll.entity.EmployeeStatus;
import com.payroll.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Employees", description = "Employee directory, profiles, and lifecycle management")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Search, filter, and paginate employees (Admin/HR)")
    public ResponseEntity<PageResponse<EmployeeDto>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(employeeService.listEmployees(search, departmentId, status, page, size));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently logged-in user's own employee profile")
    public ResponseEntity<EmployeeDto> myProfile() {
        return ResponseEntity.ok(employeeService.getMyProfile());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an employee by id (Employees can only access their own record)")
    public ResponseEntity<EmployeeDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Add a new employee (HR only)")
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Update employee details (HR only)")
    public ResponseEntity<EmployeeDto> update(@PathVariable Long id,
                                              @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployee(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Change employee status: ACTIVE, INACTIVE, or TERMINATED (HR only)")
    public ResponseEntity<EmployeeDto> updateStatus(@PathVariable Long id,
                                                    @RequestParam EmployeeStatus status) {
        return ResponseEntity.ok(employeeService.updateStatus(id, status));
    }
}
