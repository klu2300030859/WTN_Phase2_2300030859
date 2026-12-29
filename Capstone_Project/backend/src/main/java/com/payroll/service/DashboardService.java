package com.payroll.service;

import com.payroll.dto.dashboard.EmployeeDashboardDto;
import com.payroll.dto.dashboard.OrgDashboardDto;
import com.payroll.dto.leave.LeaveBalanceDto;
import com.payroll.entity.*;
import com.payroll.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;
    private final EmployeeService employeeService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;

    public DashboardService(EmployeeRepository employeeRepository,
                            DepartmentRepository departmentRepository,
                            LeaveRequestRepository leaveRequestRepository,
                            PayrollRunRepository payrollRunRepository,
                            PayslipRepository payslipRepository,
                            EmployeeService employeeService,
                            AttendanceService attendanceService,
                            LeaveService leaveService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.payrollRunRepository = payrollRunRepository;
        this.payslipRepository = payslipRepository;
        this.employeeService = employeeService;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
    }

    @Transactional(readOnly = true)
    public OrgDashboardDto getOrgDashboard() {
        OrgDashboardDto dto = new OrgDashboardDto();
        dto.setActiveHeadcount(employeeRepository.countByStatus(EmployeeStatus.ACTIVE));
        dto.setActiveDepartments(departmentRepository.findAll().stream().filter(Department::isActive).count());
        dto.setPendingLeaves(leaveRequestRepository.countByStatus(LeaveStatus.PENDING));

        List<OrgDashboardDto.DepartmentCount> split = employeeRepository.countActiveByDepartment().stream()
                .map(row -> new OrgDashboardDto.DepartmentCount((String) row[0], ((Number) row[1]).longValue()))
                .toList();
        dto.setDepartmentSplit(split);

        List<PayrollRun> recentRuns = new ArrayList<>(
                payrollRunRepository.findTop6ByStatusOrderByPayYearDescPayMonthDesc(PayrollRunStatus.FINALIZED));

        if (!recentRuns.isEmpty()) {
            PayrollRun latest = recentRuns.get(0);
            dto.setLatestPayrollPeriod(shortPeriod(latest.getPayMonth(), latest.getPayYear()));
            dto.setLatestGross(latest.getTotalGross());
            dto.setLatestNet(latest.getTotalNet());
            dto.setLatestEmployerContrib(latest.getTotalEmployerContrib());
            dto.setLatestTotalPayrollCost(latest.getTotalGross().add(latest.getTotalEmployerContrib()));
        } else {
            dto.setLatestPayrollPeriod("No finalized run yet");
            dto.setLatestGross(BigDecimal.ZERO);
            dto.setLatestNet(BigDecimal.ZERO);
            dto.setLatestEmployerContrib(BigDecimal.ZERO);
            dto.setLatestTotalPayrollCost(BigDecimal.ZERO);
        }

        Collections.reverse(recentRuns);
        List<OrgDashboardDto.PayrollTrendPoint> trend = recentRuns.stream()
                .map(r -> new OrgDashboardDto.PayrollTrendPoint(
                        shortPeriod(r.getPayMonth(), r.getPayYear()),
                        r.getTotalGross(),
                        r.getTotalNet(),
                        r.getTotalEmployerContrib(),
                        r.getTotalGross().add(r.getTotalEmployerContrib())
                ))
                .toList();
        dto.setPayrollTrend(trend);

        return dto;
    }

    @Transactional
    public EmployeeDashboardDto getEmployeeDashboard() {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        LocalDate today = LocalDate.now();

        EmployeeDashboardDto dto = new EmployeeDashboardDto();
        dto.setEmployeeCode(me.getEmployeeCode());
        dto.setEmployeeName(me.getFullName());
        dto.setDepartmentName(me.getDepartment().getName());
        dto.setDesignationTitle(me.getDesignation().getTitle());
        dto.setEffectivePresentThisMonth(
                attendanceService.countEffectivePresentDays(me.getId(), today.getYear(), today.getMonthValue()));

        List<LeaveBalanceDto> balances = leaveService.getMyBalances(today.getYear());
        dto.setLeaveBalances(balances);
        BigDecimal availablePaid = balances.stream()
                .filter(LeaveBalanceDto::isPaid)
                .map(LeaveBalanceDto::getAvailableDays)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dto.setAvailablePaidLeaves(availablePaid);

        long pending = leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(me.getId()).stream()
                .filter(lr -> lr.getStatus() == LeaveStatus.PENDING)
                .count();
        dto.setPendingLeaves(pending);

        List<Payslip> slips = payslipRepository.findByEmployeeIdAndFinalizedTrueOrderByPayYearDescPayMonthDesc(me.getId());
        if (!slips.isEmpty()) {
            Payslip latest = slips.get(0);
            dto.setLatestNetPay(latest.getNetPay());
            dto.setLatestPayPeriod(shortPeriod(latest.getPayMonth(), latest.getPayYear()));
        } else {
            dto.setLatestNetPay(BigDecimal.ZERO);
            dto.setLatestPayPeriod("None yet");
        }
        return dto;
    }

    private String shortPeriod(int month, int year) {
        return Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + year;
    }
}
