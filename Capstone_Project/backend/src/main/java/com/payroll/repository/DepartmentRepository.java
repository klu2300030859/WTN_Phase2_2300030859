package com.payroll.repository;

import com.payroll.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByNameIgnoreCase(String name);

    @Query("""
            SELECT d FROM Department d
            WHERE (:search IS NULL OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(d.code) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:active IS NULL OR d.active = :active)
            ORDER BY d.name ASC
            """)
    List<Department> searchDepartments(@Param("search") String search, @Param("active") Boolean active);
}
