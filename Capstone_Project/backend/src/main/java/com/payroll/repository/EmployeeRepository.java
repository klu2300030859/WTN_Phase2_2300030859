package com.payroll.repository;

import com.payroll.entity.Employee;
import com.payroll.entity.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUserId(Long userId);

    @EntityGraph(attributePaths = {"department", "designation", "user"})
    Optional<Employee> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"department", "designation", "user"})
    Optional<Employee> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"department", "designation"})
    List<Employee> findByStatusOrderByEmployeeCodeAsc(EmployeeStatus status);

    @EntityGraph(attributePaths = {"department", "designation", "user"})
    @Query("""
            SELECT e FROM Employee e
            WHERE (:search IS NULL
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:departmentId IS NULL OR e.department.id = :departmentId)
              AND (:status IS NULL OR e.status = :status)
            """)
    Page<Employee> searchEmployees(@Param("search") String search,
                                   @Param("departmentId") Long departmentId,
                                   @Param("status") EmployeeStatus status,
                                   Pageable pageable);

    long countByStatus(EmployeeStatus status);

    @Query("SELECT e.department.name, COUNT(e) FROM Employee e WHERE e.status = 'ACTIVE' GROUP BY e.department.name ORDER BY e.department.name")
    List<Object[]> countActiveByDepartment();
}
