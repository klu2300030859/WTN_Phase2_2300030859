package com.payroll.controller;

import com.payroll.dto.leave.*;
import com.payroll.entity.LeaveStatus;
import com.payroll.service.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@Tag(name = "Leaves", description = "Leave types, balances, requests, and HR approvals")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping("/types")
    @Operation(summary = "List active leave types")
    public ResponseEntity<List<LeaveTypeDto>> types() {
        return ResponseEntity.ok(leaveService.listLeaveTypes());
    }

    @GetMapping("/balances/me")
    @Operation(summary = "Get logged-in employee's leave balances for a year")
    public ResponseEntity<List<LeaveBalanceDto>> myBalances(
            @RequestParam(required = false) Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(leaveService.getMyBalances(targetYear));
    }

    @GetMapping("/balances/employee/{employeeId}")
    @Operation(summary = "Get an employee's leave balances (Employees can only access their own)")
    public ResponseEntity<List<LeaveBalanceDto>> employeeBalances(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(leaveService.getEmployeeBalances(employeeId, targetYear));
    }

    @GetMapping("/me")
    @Operation(summary = "List logged-in employee's leave requests")
    public ResponseEntity<List<LeaveRequestDto>> myRequests() {
        return ResponseEntity.ok(leaveService.listMyRequests());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List all leave requests with optional status filter (Admin/HR)")
    public ResponseEntity<List<LeaveRequestDto>> allRequests(
            @RequestParam(required = false) LeaveStatus status) {
        return ResponseEntity.ok(leaveService.listAllRequests(status));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'HR')")
    @Operation(summary = "Apply for leave")
    public ResponseEntity<LeaveRequestDto> apply(@Valid @RequestBody ApplyLeaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.applyLeave(request));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel your own pending leave request")
    public ResponseEntity<LeaveRequestDto> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(leaveService.cancelMyLeave(id));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Approve or reject a pending leave request (HR only)")
    public ResponseEntity<LeaveRequestDto> review(@PathVariable Long id,
                                                  @Valid @RequestBody ReviewLeaveRequest request) {
        return ResponseEntity.ok(leaveService.reviewLeave(id, request));
    }
}
