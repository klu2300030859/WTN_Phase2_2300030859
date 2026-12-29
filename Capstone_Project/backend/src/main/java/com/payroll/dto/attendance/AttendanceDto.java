package com.payroll.dto.attendance;

import com.payroll.entity.Attendance;
import com.payroll.entity.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public class AttendanceDto {

    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private LocalDate attendanceDate;
    private AttendanceStatus status;
    private LocalTime checkIn;
    private LocalTime checkOut;
    private String remarks;

    public static AttendanceDto from(Attendance a) {
        AttendanceDto dto = new AttendanceDto();
        dto.id = a.getId();
        dto.employeeId = a.getEmployee().getId();
        dto.employeeCode = a.getEmployee().getEmployeeCode();
        dto.employeeName = a.getEmployee().getFullName();
        dto.departmentName = a.getEmployee().getDepartment().getName();
        dto.attendanceDate = a.getAttendanceDate();
        dto.status = a.getStatus();
        dto.checkIn = a.getCheckIn();
        dto.checkOut = a.getCheckOut();
        dto.remarks = a.getRemarks();
        return dto;
    }

    public static AttendanceDto unmarked(com.payroll.entity.Employee e, LocalDate date) {
        AttendanceDto dto = new AttendanceDto();
        dto.employeeId = e.getId();
        dto.employeeCode = e.getEmployeeCode();
        dto.employeeName = e.getFullName();
        dto.departmentName = e.getDepartment().getName();
        dto.attendanceDate = date;
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public LocalTime getCheckIn() {
        return checkIn;
    }

    public LocalTime getCheckOut() {
        return checkOut;
    }

    public String getRemarks() {
        return remarks;
    }
}
