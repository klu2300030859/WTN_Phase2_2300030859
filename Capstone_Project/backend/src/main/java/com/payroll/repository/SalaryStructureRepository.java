package com.payroll.repository;

import com.payroll.entity.SalaryStructure;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.designation"})
    Optional<SalaryStructure> findByEmployeeId(Long employeeId);

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.designation"})
    List<SalaryStructure> findAllByOrderByEmployeeEmployeeCodeAsc();
}
