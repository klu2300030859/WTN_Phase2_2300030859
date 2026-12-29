package com.payroll.repository;

import com.payroll.entity.TaxSlab;
import com.payroll.entity.TaxType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaxSlabRepository extends JpaRepository<TaxSlab, Long> {
    List<TaxSlab> findByTaxTypeAndActiveTrueOrderBySortOrderAscMinAmountAsc(TaxType taxType);
    List<TaxSlab> findByOrderByTaxTypeAscSortOrderAscMinAmountAsc();
    void deleteByTaxType(TaxType taxType);
}
