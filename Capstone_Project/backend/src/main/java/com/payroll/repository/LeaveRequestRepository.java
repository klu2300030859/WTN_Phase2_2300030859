package com.payroll.repository;

import com.payroll.entity.LeaveRequest;
import com.payroll.entity.LeaveStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType", "reviewedBy"})
    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "leaveType", "reviewedBy"})
    Optional<LeaveRequest> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType", "reviewedBy"})
    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE (:status IS NULL OR lr.status = :status)
            ORDER BY lr.createdAt DESC
            """)
    List<LeaveRequest> findAllWithFilter(@Param("status") LeaveStatus status);

    @Query("""
            SELECT COUNT(lr) > 0 FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
              AND lr.status IN ('PENDING', 'APPROVED')
              AND lr.startDate <= :endDate
              AND lr.endDate >= :startDate
            """)
    boolean existsOverlapping(@Param("employeeId") Long employeeId,
                              @Param("startDate") LocalDate startDate,
                              @Param("endDate") LocalDate endDate);

    @EntityGraph(attributePaths = {"leaveType"})
    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
              AND lr.status = 'APPROVED'
              AND lr.leaveType.paid = false
              AND lr.startDate <= :monthEnd
              AND lr.endDate >= :monthStart
            """)
    List<LeaveRequest> findApprovedUnpaidOverlapping(@Param("employeeId") Long employeeId,
                                                     @Param("monthStart") LocalDate monthStart,
                                                     @Param("monthEnd") LocalDate monthEnd);

    long countByStatus(LeaveStatus status);
}
