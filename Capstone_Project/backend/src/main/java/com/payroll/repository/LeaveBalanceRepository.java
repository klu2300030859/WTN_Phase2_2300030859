package com.payroll.repository;

import com.payroll.entity.LeaveBalance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    @EntityGraph(attributePaths = {"leaveType"})
    List<LeaveBalance> findByEmployeeIdAndLeaveYearOrderByLeaveTypeCodeAsc(Long employeeId, int leaveYear);

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndLeaveYear(Long employeeId, Long leaveTypeId, int leaveYear);
}
