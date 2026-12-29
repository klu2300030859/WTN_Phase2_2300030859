package com.payroll.repository;

import com.payroll.entity.PayrollRun;
import com.payroll.entity.PayrollRunStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {

    boolean existsByPayMonthAndPayYear(int payMonth, int payYear);

    @EntityGraph(attributePaths = {"runBy", "finalizedBy"})
    List<PayrollRun> findAllByOrderByPayYearDescPayMonthDesc();

    @EntityGraph(attributePaths = {"runBy", "finalizedBy"})
    Optional<PayrollRun> findWithUsersById(Long id);

    @EntityGraph(attributePaths = {"runBy", "finalizedBy"})
    Optional<PayrollRun> findFirstByStatusOrderByPayYearDescPayMonthDesc(PayrollRunStatus status);

    List<PayrollRun> findTop6ByStatusOrderByPayYearDescPayMonthDesc(PayrollRunStatus status);
}
