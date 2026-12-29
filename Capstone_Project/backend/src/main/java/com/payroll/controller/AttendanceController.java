package com.payroll.controller;

import com.payroll.dto.attendance.AttendanceDto;
import com.payroll.dto.attendance.AttendanceMarkRequest;
import com.payroll.dto.attendance.BulkAttendanceRequest;
import com.payroll.dto.attendance.MonthlyAttendanceSummaryDto;
import com.payroll.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@Tag(name = "Attendance", description = "Daily attendance marking and monthly attendance summaries")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Get daily attendance sheet for all active employees")
    public ResponseEntity<List<AttendanceDto>> dailySheet(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.getDailySheet(date));
    }

    @PostMapping
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Mark or update daily attendance for one employee (HR only)")
    public ResponseEntity<AttendanceDto> mark(@Valid @RequestBody AttendanceMarkRequest request) {
        return ResponseEntity.ok(attendanceService.markAttendance(request));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Mark or update attendance for multiple employees on a date (HR only)")
    public ResponseEntity<List<AttendanceDto>> markBulk(@Valid @RequestBody BulkAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.markBulk(request));
    }

    @GetMapping("/me")
    @Operation(summary = "View logged-in employee's monthly attendance records")
    public ResponseEntity<List<AttendanceDto>> myAttendance(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getMyAttendance(year, month));
    }

    @GetMapping("/summary/me")
    @Operation(summary = "View logged-in employee's monthly attendance summary")
    public ResponseEntity<MonthlyAttendanceSummaryDto> mySummary(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getMyMonthlySummary(year, month));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "View an employee's monthly attendance (Employees can only access their own)")
    public ResponseEntity<List<AttendanceDto>> employeeAttendance(
            @PathVariable Long employeeId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getEmployeeAttendance(employeeId, year, month));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Get monthly attendance summary for all active employees (Admin/HR)")
    public ResponseEntity<List<MonthlyAttendanceSummaryDto>> orgSummary(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getOrgMonthlySummary(year, month));
    }
}
