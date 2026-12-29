package com.payroll.repository;

import com.payroll.entity.Designation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DesignationRepository extends JpaRepository<Designation, Long> {

    boolean existsByDepartmentIdAndTitleIgnoreCase(Long departmentId, String title);

    long countByDepartmentId(Long departmentId);

    @Query("""
            SELECT d FROM Designation d
            JOIN FETCH d.department dept
            WHERE (:departmentId IS NULL OR dept.id = :departmentId)
              AND (:active IS NULL OR d.active = :active)
              AND (:search IS NULL OR LOWER(d.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(dept.name) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY dept.name ASC, d.title ASC
            """)
    List<Designation> searchDesignations(@Param("departmentId") Long departmentId,
                                         @Param("active") Boolean active,
                                         @Param("search") String search);
}
