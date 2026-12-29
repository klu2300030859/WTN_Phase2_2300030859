package com.payroll.service;

import com.payroll.common.BadRequestException;
import com.payroll.common.ConflictException;
import com.payroll.common.ForbiddenOperationException;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.leave.*;
import com.payroll.entity.*;
import com.payroll.repository.LeaveBalanceRepository;
import com.payroll.repository.LeaveRequestRepository;
import com.payroll.repository.LeaveTypeRepository;
import com.payroll.repository.UserRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeService employeeService;
    private final UserRepository userRepository;

    public LeaveService(LeaveTypeRepository leaveTypeRepository,
                        LeaveBalanceRepository leaveBalanceRepository,
                        LeaveRequestRepository leaveRequestRepository,
                        EmployeeService employeeService,
                        UserRepository userRepository) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeService = employeeService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeDto> listLeaveTypes() {
        return leaveTypeRepository.findByActiveTrueOrderByCodeAsc().stream()
                .map(LeaveTypeDto::from)
                .toList();
    }

    @Transactional
    public List<LeaveBalanceDto> getMyBalances(int year) {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        return ensureAndFetchBalances(me, year);
    }

    @Transactional
    public List<LeaveBalanceDto> getEmployeeBalances(Long employeeId, int year) {
        Employee employee = employeeService.findEmployeeWithDetails(employeeId);
        employeeService.enforceReadAccess(employee);
        return ensureAndFetchBalances(employee, year);
    }

    @Transactional
    public LeaveRequestDto applyLeave(ApplyLeaveRequest request) {
        Employee employee = employeeService.getCurrentEmployeeOrThrow();
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date cannot be before start date.");
        }
        if (request.getStartDate().getYear() != request.getEndDate().getYear()) {
            throw new BadRequestException("Leave requests must stay within a single calendar year.");
        }

        LeaveType leaveType = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found with id: " + request.getLeaveTypeId()));
        if (!leaveType.isActive()) {
            throw new BadRequestException("Selected leave type is inactive.");
        }

        if (leaveRequestRepository.existsOverlapping(employee.getId(), request.getStartDate(), request.getEndDate())) {
            throw new ConflictException("You already have a pending or approved leave overlapping these dates.");
        }

        BigDecimal totalDays = BigDecimal.valueOf(ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1)
                .setScale(1, RoundingMode.HALF_UP);

        LeaveBalance balance = getOrCreateBalance(employee, leaveType, request.getStartDate().getYear());
        if (leaveType.isPaid() && balance.getAvailableDays().compareTo(totalDays) < 0) {
            throw new BadRequestException("Insufficient " + leaveType.getName()
                    + " balance. Available: " + balance.getAvailableDays() + " day(s), requested: " + totalDays + ".");
        }

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(employee);
        lr.setLeaveType(leaveType);
        lr.setStartDate(request.getStartDate());
        lr.setEndDate(request.getEndDate());
        lr.setTotalDays(totalDays);
        lr.setReason(request.getReason().trim());
        lr.setStatus(LeaveStatus.PENDING);

        return LeaveRequestDto.from(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestDto cancelMyLeave(Long requestId) {
        LeaveRequest lr = leaveRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + requestId));

        Long currentUserId = SecurityUtils.currentUserId();
        if (lr.getEmployee().getUser() == null || !lr.getEmployee().getUser().getId().equals(currentUserId)) {
            throw new ForbiddenOperationException("You can only cancel your own leave requests.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be cancelled.");
        }
        lr.setStatus(LeaveStatus.CANCELLED);
        return LeaveRequestDto.from(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestDto reviewLeave(Long requestId, ReviewLeaveRequest request) {
        LeaveRequest lr = leaveRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + requestId));

        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be reviewed.");
        }

        if (Boolean.TRUE.equals(request.getApprove())) {
            LeaveBalance balance = getOrCreateBalance(lr.getEmployee(), lr.getLeaveType(), lr.getStartDate().getYear());
            if (lr.getLeaveType().isPaid() && balance.getAvailableDays().compareTo(lr.getTotalDays()) < 0) {
                throw new BadRequestException("Employee no longer has sufficient " + lr.getLeaveType().getName() + " balance.");
            }
            balance.setUsedDays(balance.getUsedDays().add(lr.getTotalDays()));
            leaveBalanceRepository.save(balance);
            lr.setStatus(LeaveStatus.APPROVED);
        } else {
            lr.setStatus(LeaveStatus.REJECTED);
        }

        User reviewer = userRepository.getReferenceById(SecurityUtils.currentUserId());
        lr.setReviewedBy(reviewer);
        lr.setReviewedAt(LocalDateTime.now());
        lr.setReviewerComment(request.getComment() == null || request.getComment().isBlank() ? null : request.getComment().trim());

        return LeaveRequestDto.from(leaveRequestRepository.save(lr));
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> listMyRequests() {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        return leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(LeaveRequestDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> listAllRequests(LeaveStatus status) {
        return leaveRequestRepository.findAllWithFilter(status).stream()
                .map(LeaveRequestDto::from)
                .toList();
    }

    /**
     * Exact count of approved unpaid (LOP) leave days overlapping the given payroll month.
     * Used by PayrollService to calculate Loss of Pay deductions.
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateUnpaidLeaveDays(Long employeeId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();
        List<LeaveRequest> unpaidLeaves = leaveRequestRepository
                .findApprovedUnpaidOverlapping(employeeId, monthStart, monthEnd);

        long totalDays = 0;
        for (LeaveRequest lr : unpaidLeaves) {
            LocalDate effectiveStart = lr.getStartDate().isBefore(monthStart) ? monthStart : lr.getStartDate();
            LocalDate effectiveEnd = lr.getEndDate().isAfter(monthEnd) ? monthEnd : lr.getEndDate();
            if (!effectiveEnd.isBefore(effectiveStart)) {
                totalDays += ChronoUnit.DAYS.between(effectiveStart, effectiveEnd) + 1;
            }
        }
        return BigDecimal.valueOf(totalDays).setScale(1, RoundingMode.HALF_UP);
    }

    private List<LeaveBalanceDto> ensureAndFetchBalances(Employee employee, int year) {
        List<LeaveType> activeTypes = leaveTypeRepository.findByActiveTrueOrderByCodeAsc();
        for (LeaveType lt : activeTypes) {
            getOrCreateBalance(employee, lt, year);
        }
        return leaveBalanceRepository.findByEmployeeIdAndLeaveYearOrderByLeaveTypeCodeAsc(employee.getId(), year).stream()
                .map(LeaveBalanceDto::from)
                .toList();
    }

    private LeaveBalance getOrCreateBalance(Employee employee, LeaveType leaveType, int year) {
        return leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), year)
                .orElseGet(() -> leaveBalanceRepository.save(
                        new LeaveBalance(employee, leaveType, year, leaveType.getDefaultAnnualQuota())));
    }
}
