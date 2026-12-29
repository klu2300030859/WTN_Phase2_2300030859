package com.payroll.repository;

import com.payroll.entity.PayrollSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollSettingsRepository extends JpaRepository<PayrollSettings, Long> {
}
