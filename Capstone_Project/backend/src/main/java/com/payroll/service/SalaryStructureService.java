package com.payroll.service;

import com.payroll.dto.payroll.SalaryStructureDto;
import com.payroll.dto.payroll.SalaryStructureRequest;
import com.payroll.entity.Employee;
import com.payroll.entity.EmployeeStatus;
import com.payroll.entity.SalaryStructure;
import com.payroll.repository.EmployeeRepository;
import com.payroll.repository.SalaryStructureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SalaryStructureService {

    private final SalaryStructureRepository salaryRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;

    public SalaryStructureService(SalaryStructureRepository salaryRepository,
                                  EmployeeRepository employeeRepository,
                                  EmployeeService employeeService) {
        this.salaryRepository = salaryRepository;
        this.employeeRepository = employeeRepository;
        this.employeeService = employeeService;
    }

    @Transactional(readOnly = true)
    public List<SalaryStructureDto> listAllActive() {
        List<Employee> employees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        Map<Long, SalaryStructure> byEmpId = salaryRepository.findAllByOrderByEmployeeEmployeeCodeAsc().stream()
                .collect(Collectors.toMap(ss -> ss.getEmployee().getId(), ss -> ss));
        return employees.stream()
                .map(emp -> SalaryStructureDto.from(emp, byEmpId.get(emp.getId())))
                .toList();
    }

    @Transactional
    public SalaryStructureDto upsertSalary(Long employeeId, SalaryStructureRequest request) {
        Employee employee = employeeService.findEmployeeWithDetails(employeeId);
        SalaryStructure ss = salaryRepository.findByEmployeeId(employeeId)
                .orElseGet(() -> {
                    SalaryStructure created = new SalaryStructure();
                    created.setEmployee(employee);
                    return created;
                });

        ss.setBasicPay(request.getBasicPay());
        ss.setHra(request.getHra());
        ss.setDa(request.getDa());
        ss.setAllowances(request.getAllowances());
        ss.setEffectiveFrom(request.getEffectiveFrom());
        // Note: existing finalized payslips store frozen snapshots and are NEVER modified.
        return SalaryStructureDto.from(employee, salaryRepository.save(ss));
    }
}
