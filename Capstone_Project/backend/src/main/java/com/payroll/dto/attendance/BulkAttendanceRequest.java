package com.payroll.dto.attendance;

import com.payroll.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class BulkAttendanceRequest {

    @NotNull(message = "Attendance date is required")
    private LocalDate attendanceDate;

    @NotEmpty(message = "At least one attendance entry is required")
    @Valid
    private List<Entry> entries;

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public void setEntries(List<Entry> entries) {
        this.entries = entries;
    }

    public static class Entry {
        @NotNull(message = "Employee ID is required")
        private Long employeeId;

        @NotNull(message = "Attendance status is required")
        private AttendanceStatus status;

        private LocalTime checkIn;
        private LocalTime checkOut;

        @Size(max = 255)
        private String remarks;

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }

        public AttendanceStatus getStatus() {
            return status;
        }

        public void setStatus(AttendanceStatus status) {
            this.status = status;
        }

        public LocalTime getCheckIn() {
            return checkIn;
        }

        public void setCheckIn(LocalTime checkIn) {
            this.checkIn = checkIn;
        }

        public LocalTime getCheckOut() {
            return checkOut;
        }

        public void setCheckOut(LocalTime checkOut) {
            this.checkOut = checkOut;
        }

        public String getRemarks() {
            return remarks;
        }

        public void setRemarks(String remarks) {
            this.remarks = remarks;
        }
    }
}
