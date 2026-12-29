package com.payroll.repository;

import com.payroll.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {
    List<LeaveType> findByActiveTrueOrderByCodeAsc();
    Optional<LeaveType> findByCodeIgnoreCase(String code);
}
