package com.payroll.controller;

import com.payroll.dto.dashboard.EmployeeDashboardDto;
import com.payroll.dto.dashboard.OrgDashboardDto;
import com.payroll.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "Role-aware KPIs and analytics summaries")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/org")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Organization dashboard: headcount, department split, payroll cost, pending leaves")
    public ResponseEntity<OrgDashboardDto> orgDashboard() {
        return ResponseEntity.ok(dashboardService.getOrgDashboard());
    }

    @GetMapping("/me")
    @Operation(summary = "Personal dashboard summary for the logged-in employee")
    public ResponseEntity<EmployeeDashboardDto> myDashboard() {
        return ResponseEntity.ok(dashboardService.getEmployeeDashboard());
    }
}
