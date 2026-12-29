package com.payroll.service;

import com.payroll.common.BadRequestException;
import com.payroll.dto.attendance.AttendanceDto;
import com.payroll.dto.attendance.AttendanceMarkRequest;
import com.payroll.dto.attendance.BulkAttendanceRequest;
import com.payroll.dto.attendance.MonthlyAttendanceSummaryDto;
import com.payroll.entity.*;
import com.payroll.repository.AttendanceRepository;
import com.payroll.repository.EmployeeRepository;
import com.payroll.repository.UserRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final UserRepository userRepository;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EmployeeRepository employeeRepository,
                             EmployeeService employeeService,
                             UserRepository userRepository) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
        this.employeeService = employeeService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getDailySheet(LocalDate date) {
        List<Employee> activeEmployees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        Map<Long, Attendance> existingByEmpId = attendanceRepository.findByAttendanceDate(date).stream()
                .collect(Collectors.toMap(a -> a.getEmployee().getId(), a -> a));

        return activeEmployees.stream()
                .map(emp -> existingByEmpId.containsKey(emp.getId())
                        ? AttendanceDto.from(existingByEmpId.get(emp.getId()))
                        : AttendanceDto.unmarked(emp, date))
                .toList();
    }

    @Transactional
    public AttendanceDto markAttendance(AttendanceMarkRequest request) {
        validateTimes(request.getCheckIn(), request.getCheckOut());
        Employee employee = employeeService.findEmployeeWithDetails(request.getEmployeeId());
        User marker = userRepository.getReferenceById(SecurityUtils.currentUserId());
        Attendance record = upsertRecord(employee, request.getAttendanceDate(), request.getStatus(),
                request.getCheckIn(), request.getCheckOut(), request.getRemarks(), marker);
        return AttendanceDto.from(record);
    }

    @Transactional
    public List<AttendanceDto> markBulk(BulkAttendanceRequest request) {
        User marker = userRepository.getReferenceById(SecurityUtils.currentUserId());
        List<AttendanceDto> saved = new ArrayList<>();
        for (BulkAttendanceRequest.Entry entry : request.getEntries()) {
            validateTimes(entry.getCheckIn(), entry.getCheckOut());
            Employee employee = employeeService.findEmployeeWithDetails(entry.getEmployeeId());
            Attendance record = upsertRecord(employee, request.getAttendanceDate(), entry.getStatus(),
                    entry.getCheckIn(), entry.getCheckOut(), entry.getRemarks(), marker);
            saved.add(AttendanceDto.from(record));
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getMyAttendance(int year, int month) {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        return loadEmployeeMonth(me.getId(), year, month);
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceSummaryDto getMyMonthlySummary(int year, int month) {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        return summarizeEmployee(me, loadEmployeeEntities(me.getId(), year, month), year, month);
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getEmployeeAttendance(Long employeeId, int year, int month) {
        Employee employee = employeeService.findEmployeeWithDetails(employeeId);
        employeeService.enforceReadAccess(employee);
        return loadEmployeeMonth(employee.getId(), year, month);
    }

    @Transactional(readOnly = true)
    public List<MonthlyAttendanceSummaryDto> getOrgMonthlySummary(int year, int month) {
        validateYearMonth(year, month);
        YearMonth ym = YearMonth.of(year, month);
        List<Employee> employees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        Map<Long, List<Attendance>> grouped = attendanceRepository
                .findByAttendanceDateBetweenOrderByAttendanceDateAsc(ym.atDay(1), ym.atEndOfMonth())
                .stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));

        return employees.stream()
                .map(emp -> summarizeEmployee(emp, grouped.getOrDefault(emp.getId(), List.of()), year, month))
                .toList();
    }

    public BigDecimal countEffectivePresentDays(Long employeeId, int year, int month) {
        List<Attendance> records = loadEmployeeEntities(employeeId, year, month);
        return computeEffectivePresent(records);
    }

    private List<AttendanceDto> loadEmployeeMonth(Long employeeId, int year, int month) {
        return loadEmployeeEntities(employeeId, year, month).stream()
                .map(AttendanceDto::from)
                .toList();
    }

    private List<Attendance> loadEmployeeEntities(Long employeeId, int year, int month) {
        validateYearMonth(year, month);
        YearMonth ym = YearMonth.of(year, month);
        return attendanceRepository.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                employeeId, ym.atDay(1), ym.atEndOfMonth());
    }

    private MonthlyAttendanceSummaryDto summarizeEmployee(Employee emp, List<Attendance> records, int year, int month) {
        int present = 0;
        int halfDay = 0;
        int absent = 0;
        int leave = 0;
        int holiday = 0;

        for (Attendance a : records) {
            switch (a.getStatus()) {
                case PRESENT -> present++;
                case HALF_DAY -> halfDay++;
                case ABSENT -> absent++;
                case LEAVE -> leave++;
                case HOLIDAY -> holiday++;
            }
        }
        BigDecimal effective = BigDecimal.valueOf(present)
                .add(BigDecimal.valueOf(halfDay).multiply(new BigDecimal("0.5")))
                .setScale(1, RoundingMode.HALF_UP);

        return new MonthlyAttendanceSummaryDto(
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                emp.getDepartment().getName(),
                year,
                month,
                records.size(),
                present,
                halfDay,
                absent,
                leave,
                holiday,
                effective
        );
    }

    private BigDecimal computeEffectivePresent(List<Attendance> records) {
        int present = 0;
        int halfDay = 0;
        for (Attendance a : records) {
            if (a.getStatus() == AttendanceStatus.PRESENT) {
                present++;
            } else if (a.getStatus() == AttendanceStatus.HALF_DAY) {
                halfDay++;
            }
        }
        return BigDecimal.valueOf(present)
                .add(BigDecimal.valueOf(halfDay).multiply(new BigDecimal("0.5")))
                .setScale(1, RoundingMode.HALF_UP);
    }

    private Attendance upsertRecord(Employee employee, LocalDate date, AttendanceStatus status,
                                    LocalTime checkIn, LocalTime checkOut, String remarks, User marker) {
        Attendance attendance = attendanceRepository.findByEmployeeIdAndAttendanceDate(employee.getId(), date)
                .orElseGet(Attendance::new);
        attendance.setEmployee(employee);
        attendance.setAttendanceDate(date);
        attendance.setStatus(status);
        attendance.setCheckIn(checkIn);
        attendance.setCheckOut(checkOut);
        attendance.setRemarks(remarks == null || remarks.isBlank() ? null : remarks.trim());
        attendance.setMarkedBy(marker);
        return attendanceRepository.save(attendance);
    }

    private void validateTimes(LocalTime checkIn, LocalTime checkOut) {
        if (checkIn != null && checkOut != null && checkOut.isBefore(checkIn)) {
            throw new BadRequestException("Check-out time cannot be earlier than check-in time.");
        }
    }

    private void validateYearMonth(int year, int month) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12.");
        }
        if (year < 2000 || year > 2100) {
            throw new BadRequestException("Year must be between 2000 and 2100.");
        }
    }
}
