package com.payroll.service;

import com.payroll.common.BadRequestException;
import com.payroll.dto.payroll.PayrollSettingsDto;
import com.payroll.dto.payroll.TaxSlabDto;
import com.payroll.entity.PayrollSettings;
import com.payroll.entity.TaxSlab;
import com.payroll.entity.TaxType;
import com.payroll.entity.User;
import com.payroll.repository.PayrollSettingsRepository;
import com.payroll.repository.TaxSlabRepository;
import com.payroll.repository.UserRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class PayrollSettingsService {

    private final PayrollSettingsRepository settingsRepository;
    private final TaxSlabRepository taxSlabRepository;
    private final UserRepository userRepository;

    public PayrollSettingsService(PayrollSettingsRepository settingsRepository,
                                  TaxSlabRepository taxSlabRepository,
                                  UserRepository userRepository) {
        this.settingsRepository = settingsRepository;
        this.taxSlabRepository = taxSlabRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PayrollSettings getSettingsEntity() {
        return settingsRepository.findById(PayrollSettings.SINGLETON_ID)
                .orElseGet(() -> settingsRepository.save(new PayrollSettings()));
    }

    @Transactional
    public PayrollSettingsDto getSettings() {
        return PayrollSettingsDto.from(getSettingsEntity());
    }

    @Transactional
    public PayrollSettingsDto updateSettings(PayrollSettingsDto dto) {
        PayrollSettings settings = getSettingsEntity();
        User editor = userRepository.getReferenceById(SecurityUtils.currentUserId());
        settings.setPfEmployeePercent(dto.getPfEmployeePercent());
        settings.setPfEmployerPercent(dto.getPfEmployerPercent());
        settings.setPfWageCeiling(dto.getPfWageCeiling());
        settings.setEsiEmployeePercent(dto.getEsiEmployeePercent());
        settings.setEsiEmployerPercent(dto.getEsiEmployerPercent());
        settings.setEsiGrossCeiling(dto.getEsiGrossCeiling());
        settings.setStandardDeductionAnnual(dto.getStandardDeductionAnnual());
        settings.setWorkingDaysBasis(dto.getWorkingDaysBasis());
        settings.setTdsEnabled(dto.isTdsEnabled());
        settings.setUpdatedBy(editor);
        return PayrollSettingsDto.from(settingsRepository.save(settings));
    }

    @Transactional(readOnly = true)
    public List<TaxSlabDto> listSlabs() {
        return taxSlabRepository.findByOrderByTaxTypeAscSortOrderAscMinAmountAsc().stream()
                .map(TaxSlabDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaxSlab> getActiveSlabs(TaxType type) {
        return taxSlabRepository.findByTaxTypeAndActiveTrueOrderBySortOrderAscMinAmountAsc(type);
    }

    @Transactional
    public List<TaxSlabDto> replaceSlabs(TaxType taxType, List<TaxSlabDto> slabs) {
        if (slabs == null || slabs.isEmpty()) {
            throw new BadRequestException("At least one tax slab is required.");
        }
        List<TaxSlabDto> sorted = slabs.stream()
                .sorted(Comparator.comparing(TaxSlabDto::getMinAmount))
                .toList();

        for (TaxSlabDto s : sorted) {
            if (s.getMaxAmount() != null && s.getMaxAmount().compareTo(s.getMinAmount()) < 0) {
                throw new BadRequestException("Slab max amount cannot be less than min amount.");
            }
            if (s.getMinAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Slab min amount cannot be negative.");
            }
        }

        taxSlabRepository.deleteByTaxType(taxType);
        taxSlabRepository.flush();

        int order = 1;
        for (TaxSlabDto s : sorted) {
            TaxSlab entity = new TaxSlab(taxType, s.getMinAmount(), s.getMaxAmount(), s.getRateType(), s.getRateValue(), order++);
            entity.setActive(s.isActive());
            taxSlabRepository.save(entity);
        }

        return taxSlabRepository.findByTaxTypeAndActiveTrueOrderBySortOrderAscMinAmountAsc(taxType).stream()
                .map(TaxSlabDto::from)
                .toList();
    }
}
