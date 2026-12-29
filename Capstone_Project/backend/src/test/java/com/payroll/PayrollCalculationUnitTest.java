package com.payroll;

import com.payroll.entity.PayrollSettings;
import com.payroll.entity.TaxRateType;
import com.payroll.entity.TaxSlab;
import com.payroll.entity.TaxType;
import com.payroll.service.PayrollCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PayrollCalculationUnitTest {

    private PayrollCalculationService calcService;
    private PayrollSettings settings;
    private List<TaxSlab> ptSlabs;
    private List<TaxSlab> tdsSlabs;

    @BeforeEach
    void setUp() {
        calcService = new PayrollCalculationService();
        settings = new PayrollSettings();
        settings.setPfEmployeePercent(new BigDecimal("12.00"));
        settings.setPfEmployerPercent(new BigDecimal("12.00"));
        settings.setPfWageCeiling(new BigDecimal("15000.00"));
        settings.setEsiEmployeePercent(new BigDecimal("0.75"));
        settings.setEsiEmployerPercent(new BigDecimal("3.25"));
        settings.setEsiGrossCeiling(new BigDecimal("21000.00"));
        settings.setStandardDeductionAnnual(new BigDecimal("50000.00"));
        settings.setTdsEnabled(true);

        ptSlabs = List.of(
                new TaxSlab(TaxType.PT, new BigDecimal("0.00"), new BigDecimal("10000.00"), TaxRateType.FLAT, new BigDecimal("0.00"), 1),
                new TaxSlab(TaxType.PT, new BigDecimal("10000.01"), new BigDecimal("15000.00"), TaxRateType.FLAT, new BigDecimal("150.00"), 2),
                new TaxSlab(TaxType.PT, new BigDecimal("15000.01"), null, TaxRateType.FLAT, new BigDecimal("200.00"), 3)
        );

        tdsSlabs = List.of(
                new TaxSlab(TaxType.TDS, new BigDecimal("0.00"), new BigDecimal("300000.00"), TaxRateType.PERCENT, new BigDecimal("0.00"), 1),
                new TaxSlab(TaxType.TDS, new BigDecimal("300000.01"), new BigDecimal("600000.00"), TaxRateType.PERCENT, new BigDecimal("5.00"), 2),
                new TaxSlab(TaxType.TDS, new BigDecimal("600000.01"), new BigDecimal("1000000.00"), TaxRateType.PERCENT, new BigDecimal("10.00"), 3),
                new TaxSlab(TaxType.TDS, new BigDecimal("1000000.01"), null, TaxRateType.PERCENT, new BigDecimal("20.00"), 4)
        );
    }

    @Test
    void calculatesEsiAndPfWithoutCeilingForLowGross() {
        // Basic 10,000 + HRA 4,000 + DA 2,000 + Allow 4,000 = Gross 20,000 (<= 21,000 -> ESI applies)
        var r = calcService.calculate(
                new BigDecimal("10000"), new BigDecimal("4000"), new BigDecimal("2000"), new BigDecimal("4000"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), BigDecimal.ZERO
        );

        assertEquals(new BigDecimal("20000.00"), r.grossPay());
        assertEquals(new BigDecimal("10000.00"), r.pfWageUsed());
        assertEquals(new BigDecimal("1200.00"), r.employeePf());
        assertEquals(new BigDecimal("1200.00"), r.employerPf());
        assertEquals(new BigDecimal("150.00"), r.employeeEsi());  // 0.75% of 20,000
        assertEquals(new BigDecimal("650.00"), r.employerEsi());  // 3.25% of 20,000
        assertEquals(new BigDecimal("200.00"), r.professionalTax());
        assertEquals(new BigDecimal("0.00"), r.tds());            // Annual taxable 190,000 < 300,000
        assertEquals(new BigDecimal("1550.00"), r.totalDeductions());
        // Net = 20,000 - 1,550 = 18,450 (employer 1,850 NOT deducted!)
        assertEquals(new BigDecimal("18450.00"), r.netPay());
        assertEquals(new BigDecimal("1850.00"), r.employerTotal());
    }

    @Test
    void enforcesExactEsiThresholdBoundaryAt21000() {
        var atLimit = calcService.calculate(
                new BigDecimal("12000"), new BigDecimal("4000"), new BigDecimal("2000"), new BigDecimal("3000"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), BigDecimal.ZERO
        );
        assertEquals(new BigDecimal("21000.00"), atLimit.grossPay());
        assertEquals(new BigDecimal("157.50"), atLimit.employeeEsi());
        assertEquals(new BigDecimal("682.50"), atLimit.employerEsi());

        var aboveLimit = calcService.calculate(
                new BigDecimal("12000"), new BigDecimal("4000"), new BigDecimal("2000"), new BigDecimal("3000.01"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), BigDecimal.ZERO
        );
        assertEquals(new BigDecimal("21000.01"), aboveLimit.grossPay());
        assertEquals(new BigDecimal("0.00"), aboveLimit.employeeEsi());
        assertEquals(new BigDecimal("0.00"), aboveLimit.employerEsi());
    }

    @Test
    void capsPfAtWageCeilingAndAppliesProgressiveTds() {
        // Basic 40,000 + HRA 16,000 + DA 4,000 + Allow 10,000 = Gross 70,000
        // Annual gross = 840,000; minus std deduction 50,000 = taxable 790,000
        // Tax: 0..300k @0% = 0; 300k..600k @5% = 15,000; 600k..790k @10% = 19,000 => 34,000/12 = 2,833.33
        var r = calcService.calculate(
                new BigDecimal("40000"), new BigDecimal("16000"), new BigDecimal("4000"), new BigDecimal("10000"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), BigDecimal.ZERO
        );

        assertEquals(new BigDecimal("70000.00"), r.grossPay());
        assertEquals(new BigDecimal("15000.00"), r.pfWageUsed());
        assertEquals(new BigDecimal("1800.00"), r.employeePf());
        assertEquals(new BigDecimal("1800.00"), r.employerPf());
        assertEquals(new BigDecimal("0.00"), r.employeeEsi());
        assertEquals(new BigDecimal("200.00"), r.professionalTax());
        assertEquals(new BigDecimal("2833.33"), r.tds());
        assertEquals(new BigDecimal("4833.33"), r.totalDeductions());
        assertEquals(new BigDecimal("65166.67"), r.netPay());
    }

    @Test
    void deductsLopForUnpaidLeavesAndFloorsNetAtZero() {
        // Gross = 30,000 over 30 days -> ₹1,000/day, 3 unpaid days => LOP ₹3,000
        var r = calcService.calculate(
                new BigDecimal("15000"), new BigDecimal("8000"), new BigDecimal("2000"), new BigDecimal("5000"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), new BigDecimal("3")
        );
        assertEquals(new BigDecimal("3000.00"), r.lopAmount());
        assertEquals(new BigDecimal("1800.00"), r.employeePf());
        assertEquals(new BigDecimal("200.00"), r.professionalTax());
        // Annual gross = 360k, taxable = 310k -> 5% of 10k = 500/12 = 41.67
        assertEquals(new BigDecimal("41.67"), r.tds());
        // Net = 30,000 - 3,000 - 2,041.67 = 24,958.33
        assertEquals(new BigDecimal("24958.33"), r.netPay());

        // Extreme LOP (30 unpaid days) floors Net at 0.00
        var extreme = calcService.calculate(
                new BigDecimal("15000"), new BigDecimal("8000"), new BigDecimal("2000"), new BigDecimal("5000"),
                settings, ptSlabs, tdsSlabs, new BigDecimal("30"), new BigDecimal("30")
        );
        assertEquals(new BigDecimal("30000.00"), extreme.lopAmount());
        assertEquals(new BigDecimal("0.00"), extreme.netPay());
    }
}
