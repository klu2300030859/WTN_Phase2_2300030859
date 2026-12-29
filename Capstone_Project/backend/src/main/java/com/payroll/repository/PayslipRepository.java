package com.payroll.repository;

import com.payroll.entity.Payslip;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {

    @EntityGraph(attributePaths = {"employee", "payrollRun"})
    List<Payslip> findByPayrollRunIdOrderByEmpCodeSnapshotAsc(Long payrollRunId);

    @EntityGraph(attributePaths = {"employee", "employee.user", "payrollRun"})
    Optional<Payslip> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"employee", "payrollRun"})
    List<Payslip> findByEmployeeIdAndFinalizedTrueOrderByPayYearDescPayMonthDesc(Long employeeId);

    @EntityGraph(attributePaths = {"employee", "payrollRun"})
    List<Payslip> findByFinalizedTrueOrderByPayYearDescPayMonthDescEmpCodeSnapshotAsc();

    @EntityGraph(attributePaths = {"employee", "payrollRun"})
    List<Payslip> findByPayYearAndPayMonthOrderByEmpCodeSnapshotAsc(int payYear, int payMonth);

    void deleteByPayrollRunId(Long payrollRunId);
}
