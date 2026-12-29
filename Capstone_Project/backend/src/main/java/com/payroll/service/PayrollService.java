package com.payroll.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.common.BadRequestException;
import com.payroll.common.ConflictException;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.payroll.PayrollRunDto;
import com.payroll.dto.payroll.PayslipDto;
import com.payroll.entity.*;
import com.payroll.repository.*;
import com.payroll.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PayrollService {

    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;
    private final SalaryStructureRepository salaryRepository;
    private final PayrollSettingsService settingsService;
    private final PayrollCalculationService calcService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public PayrollService(PayrollRunRepository payrollRunRepository,
                          PayslipRepository payslipRepository,
                          SalaryStructureRepository salaryRepository,
                          PayrollSettingsService settingsService,
                          PayrollCalculationService calcService,
                          AttendanceService attendanceService,
                          LeaveService leaveService,
                          UserRepository userRepository,
                          ObjectMapper objectMapper) {
        this.payrollRunRepository = payrollRunRepository;
        this.payslipRepository = payslipRepository;
        this.salaryRepository = salaryRepository;
        this.settingsService = settingsService;
        this.calcService = calcService;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<PayrollRunDto> listRuns() {
        return payrollRunRepository.findAllByOrderByPayYearDescPayMonthDesc().stream()
                .map(run -> PayrollRunDto.from(run, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollRunDto getRunDetails(Long runId) {
        PayrollRun run = payrollRunRepository.findWithUsersById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found with id: " + runId));
        List<PayslipDto> slips = payslipRepository.findByPayrollRunIdOrderByEmpCodeSnapshotAsc(runId).stream()
                .map(PayslipDto::from)
                .toList();
        return PayrollRunDto.from(run, slips);
    }

    @Transactional
    public PayrollRunDto generateDraftRun(int year, int month) {
        User runner = userRepository.getReferenceById(SecurityUtils.currentUserId());
        return generateDraftRunInternal(year, month, runner);
    }

    @Transactional
    public PayrollRunDto generateDraftRunInternal(int year, int month, User runner) {
        if (payrollRunRepository.existsByPayMonthAndPayYear(month, year)) {
            throw new ConflictException("Payroll for " + month + "/" + year + " already exists.");
        }

        List<SalaryStructure> activeSalaries = salaryRepository.findAllByOrderByEmployeeEmployeeCodeAsc().stream()
                .filter(ss -> ss.getEmployee().getStatus() == EmployeeStatus.ACTIVE)
                .toList();
        if (activeSalaries.isEmpty()) {
            throw new BadRequestException("No active employees have a configured salary structure yet.");
        }

        PayrollSettings settings = settingsService.getSettingsEntity();
        List<TaxSlab> ptSlabs = settingsService.getActiveSlabs(TaxType.PT);
        List<TaxSlab> tdsSlabs = settingsService.getActiveSlabs(TaxType.TDS);

        int daysInMonth = settings.getWorkingDaysBasis() > 0
                ? settings.getWorkingDaysBasis()
                : YearMonth.of(year, month).lengthOfMonth();
        BigDecimal workingDays = BigDecimal.valueOf(daysInMonth).setScale(1, RoundingMode.HALF_UP);
        String ruleSnapshot = buildRuleSnapshotJson(settings, daysInMonth);

        PayrollRun run = new PayrollRun();
        run.setPayMonth(month);
        run.setPayYear(year);
        run.setStatus(PayrollRunStatus.DRAFT);
        run.setRunBy(runner);
        run = payrollRunRepository.save(run);

        BigDecimal sumGross = BigDecimal.ZERO;
        BigDecimal sumDeductions = BigDecimal.ZERO;
        BigDecimal sumNet = BigDecimal.ZERO;
        BigDecimal sumEmployer = BigDecimal.ZERO;

        List<Payslip> generated = new ArrayList<>();
        for (SalaryStructure ss : activeSalaries) {
            Employee emp = ss.getEmployee();
            BigDecimal presentDays = attendanceService.countEffectivePresentDays(emp.getId(), year, month);
            BigDecimal unpaidDays = leaveService.calculateUnpaidLeaveDays(emp.getId(), year, month);

            PayrollCalculationService.CalculationResult calc = calcService.calculate(
                    ss.getBasicPay(), ss.getHra(), ss.getDa(), ss.getAllowances(),
                    settings, ptSlabs, tdsSlabs, workingDays, unpaidDays
            );

            Payslip p = new Payslip();
            p.setPayrollRun(run);
            p.setEmployee(emp);
            p.setPayMonth(month);
            p.setPayYear(year);
            // Frozen employee snapshots
            p.setEmpCodeSnapshot(emp.getEmployeeCode());
            p.setEmpNameSnapshot(emp.getFullName());
            p.setDeptNameSnapshot(emp.getDepartment().getName());
            p.setDesigTitleSnapshot(emp.getDesignation().getTitle());
            // Earnings & LOP
            p.setBasicPay(calc.basicPay());
            p.setHra(calc.hra());
            p.setDa(calc.da());
            p.setAllowances(calc.allowances());
            p.setGrossPay(calc.grossPay());
            p.setWorkingDays(workingDays);
            p.setPresentDays(presentDays);
            p.setUnpaidLeaveDays(unpaidDays);
            p.setLopAmount(calc.lopAmount());
            // Deductions & Employer contributions
            p.setPfWageUsed(calc.pfWageUsed());
            p.setEmployeePf(calc.employeePf());
            p.setEmployeeEsi(calc.employeeEsi());
            p.setProfessionalTax(calc.professionalTax());
            p.setTds(calc.tds());
            p.setTotalDeductions(calc.totalDeductions());
            p.setEmployerPf(calc.employerPf());
            p.setEmployerEsi(calc.employerEsi());
            p.setNetPay(calc.netPay());
            p.setRuleSnapshotJson(ruleSnapshot);
            p.setFinalized(false);
            generated.add(payslipRepository.save(p));

            sumGross = sumGross.add(calc.grossPay());
            sumDeductions = sumDeductions.add(calc.totalDeductions());
            sumNet = sumNet.add(calc.netPay());
            sumEmployer = sumEmployer.add(calc.employerTotal());
        }

        run.setTotalEmployees(generated.size());
        run.setTotalGross(sumGross.setScale(2, RoundingMode.HALF_UP));
        run.setTotalDeductions(sumDeductions.setScale(2, RoundingMode.HALF_UP));
        run.setTotalNet(sumNet.setScale(2, RoundingMode.HALF_UP));
        run.setTotalEmployerContrib(sumEmployer.setScale(2, RoundingMode.HALF_UP));
        run = payrollRunRepository.save(run);

        return PayrollRunDto.from(run, generated.stream().map(PayslipDto::from).toList());
    }

    @Transactional
    public PayrollRunDto finalizeRun(Long runId) {
        User finalizer = userRepository.getReferenceById(SecurityUtils.currentUserId());
        return finalizeRunInternal(runId, finalizer);
    }

    @Transactional
    public PayrollRunDto finalizeRunInternal(Long runId, User finalizer) {
        PayrollRun run = payrollRunRepository.findWithUsersById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found with id: " + runId));
        if (run.getStatus() == PayrollRunStatus.FINALIZED) {
            throw new ConflictException("Payroll run is already finalized and locked.");
        }

        List<Payslip> slips = payslipRepository.findByPayrollRunIdOrderByEmpCodeSnapshotAsc(runId);
        for (Payslip slip : slips) {
            slip.setFinalized(true);
            payslipRepository.save(slip);
        }

        run.setStatus(PayrollRunStatus.FINALIZED);
        run.setFinalizedBy(finalizer);
        run.setFinalizedAt(LocalDateTime.now());
        run = payrollRunRepository.save(run);

        return PayrollRunDto.from(run, slips.stream().map(PayslipDto::from).toList());
    }

    @Transactional
    public void deleteDraftRun(Long runId) {
        PayrollRun run = payrollRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found with id: " + runId));
        if (run.getStatus() == PayrollRunStatus.FINALIZED) {
            throw new ConflictException("Finalized payroll runs cannot be deleted or modified.");
        }
        payslipRepository.deleteByPayrollRunId(runId);
        payrollRunRepository.delete(run);
    }

    private String buildRuleSnapshotJson(PayrollSettings settings, int workingDays) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("pfEmployeePercent", settings.getPfEmployeePercent());
        snapshot.put("pfEmployerPercent", settings.getPfEmployerPercent());
        snapshot.put("pfWageCeiling", settings.getPfWageCeiling());
        snapshot.put("esiEmployeePercent", settings.getEsiEmployeePercent());
        snapshot.put("esiEmployerPercent", settings.getEsiEmployerPercent());
        snapshot.put("esiGrossCeiling", settings.getEsiGrossCeiling());
        snapshot.put("standardDeductionAnnual", settings.getStandardDeductionAnnual());
        snapshot.put("tdsEnabled", settings.isTdsEnabled());
        snapshot.put("workingDaysUsed", workingDays);
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }
}
