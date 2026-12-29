package com.payroll.repository;

import com.payroll.entity.Attendance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    List<Attendance> findByAttendanceDate(LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            Long employeeId, LocalDate start, LocalDate end);

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateAsc(LocalDate start, LocalDate end);
}
