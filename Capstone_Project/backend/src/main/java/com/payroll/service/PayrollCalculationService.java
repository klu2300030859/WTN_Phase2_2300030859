package com.payroll.service;

import com.payroll.entity.PayrollSettings;
import com.payroll.entity.TaxRateType;
import com.payroll.entity.TaxSlab;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Pure, stateless payroll calculation engine using BigDecimal everywhere.
 * Easy to read, unit test, and explain in a project review.
 */
@Service
public class PayrollCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    public CalculationResult calculate(BigDecimal basic,
                                       BigDecimal hra,
                                       BigDecimal da,
                                       BigDecimal allowances,
                                       PayrollSettings settings,
                                       List<TaxSlab> ptSlabs,
                                       List<TaxSlab> tdsSlabs,
                                       BigDecimal workingDays,
                                       BigDecimal unpaidLeaveDays) {

        BigDecimal safeBasic = money(basic);
        BigDecimal safeHra = money(hra);
        BigDecimal safeDa = money(da);
        BigDecimal safeAllowances = money(allowances);
        BigDecimal safeUnpaid = unpaidLeaveDays == null ? BigDecimal.ZERO : unpaidLeaveDays.max(BigDecimal.ZERO);

        // 1. Gross = Basic + HRA + DA + Allowances
        BigDecimal gross = money(safeBasic.add(safeHra).add(safeDa).add(safeAllowances));

        // 2. Loss of Pay (LOP) for approved unpaid leaves
        BigDecimal lopAmount = ZERO;
        if (safeUnpaid.compareTo(BigDecimal.ZERO) > 0 && workingDays != null && workingDays.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal dailyRate = gross.divide(workingDays, 6, RoundingMode.HALF_UP);
            lopAmount = money(dailyRate.multiply(safeUnpaid)).min(gross);
        }

        // 3. Provident Fund (PF) on min(Basic, pfWageCeiling)
        BigDecimal pfWageUsed = safeBasic.min(money(settings.getPfWageCeiling()));
        BigDecimal employeePf = percentOf(pfWageUsed, settings.getPfEmployeePercent());
        BigDecimal employerPf = percentOf(pfWageUsed, settings.getPfEmployerPercent());

        // 4. ESI: applicable only when Gross <= esiGrossCeiling (default ₹21,000)
        BigDecimal employeeEsi = ZERO;
        BigDecimal employerEsi = ZERO;
        if (gross.compareTo(money(settings.getEsiGrossCeiling())) <= 0) {
            employeeEsi = percentOf(gross, settings.getEsiEmployeePercent());
            employerEsi = percentOf(gross, settings.getEsiEmployerPercent());
        }

        // 5. Professional Tax (monthly slab lookup)
        BigDecimal professionalTax = calculateProfessionalTax(gross, ptSlabs);

        // 6. TDS (simplified annual progressive slabs / 12)
        BigDecimal tds = settings.isTdsEnabled()
                ? calculateMonthlyTds(gross, settings.getStandardDeductionAnnual(), tdsSlabs)
                : ZERO;

        // 7. Net Pay = Gross - LOP - Employee Deductions (Employer contributions NOT deducted)
        BigDecimal totalDeductions = money(employeePf.add(employeeEsi).add(professionalTax).add(tds));
        BigDecimal netPay = money(gross.subtract(lopAmount).subtract(totalDeductions)).max(ZERO);

        return new CalculationResult(
                safeBasic, safeHra, safeDa, safeAllowances, gross,
                lopAmount, pfWageUsed, employeePf, employeeEsi,
                professionalTax, tds, totalDeductions,
                employerPf, employerEsi, netPay
        );
    }

    private BigDecimal calculateProfessionalTax(BigDecimal monthlyGross, List<TaxSlab> ptSlabs) {
        if (ptSlabs == null || ptSlabs.isEmpty()) {
            return ZERO;
        }
        return ptSlabs.stream()
                .filter(TaxSlab::isActive)
                .sorted(Comparator.comparingInt(TaxSlab::getSortOrder).thenComparing(TaxSlab::getMinAmount))
                .filter(slab -> monthlyGross.compareTo(slab.getMinAmount()) >= 0
                        && (slab.getMaxAmount() == null || monthlyGross.compareTo(slab.getMaxAmount()) <= 0))
                .findFirst()
                .map(slab -> slab.getRateType() == TaxRateType.FLAT
                        ? money(slab.getRateValue())
                        : percentOf(monthlyGross, slab.getRateValue()))
                .orElse(ZERO);
    }

    private BigDecimal calculateMonthlyTds(BigDecimal monthlyGross, BigDecimal standardDeductionAnnual, List<TaxSlab> tdsSlabs) {
        if (tdsSlabs == null || tdsSlabs.isEmpty()) {
            return ZERO;
        }
        BigDecimal annualGross = monthlyGross.multiply(TWELVE);
        BigDecimal deduction = standardDeductionAnnual == null ? BigDecimal.ZERO : standardDeductionAnnual;
        BigDecimal annualTaxable = annualGross.subtract(deduction).max(BigDecimal.ZERO);

        if (annualTaxable.compareTo(BigDecimal.ZERO) <= 0) {
            return ZERO;
        }

        List<TaxSlab> sorted = tdsSlabs.stream()
                .filter(TaxSlab::isActive)
                .sorted(Comparator.comparingInt(TaxSlab::getSortOrder).thenComparing(TaxSlab::getMinAmount))
                .toList();

        BigDecimal annualTax = BigDecimal.ZERO;
        BigDecimal previousUpper = BigDecimal.ZERO;

        for (TaxSlab slab : sorted) {
            if (annualTaxable.compareTo(previousUpper) <= 0) {
                break;
            }
            BigDecimal upper = slab.getMaxAmount() == null
                    ? annualTaxable
                    : slab.getMaxAmount().min(annualTaxable);
            BigDecimal bracketAmount = upper.subtract(previousUpper).max(BigDecimal.ZERO);

            if (slab.getRateType() == TaxRateType.PERCENT) {
                annualTax = annualTax.add(bracketAmount.multiply(slab.getRateValue()).divide(HUNDRED, 6, RoundingMode.HALF_UP));
            } else if (bracketAmount.compareTo(BigDecimal.ZERO) > 0) {
                annualTax = annualTax.add(slab.getRateValue());
            }

            if (slab.getMaxAmount() == null) {
                break;
            }
            previousUpper = slab.getMaxAmount();
        }

        return annualTax.divide(TWELVE, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentOf(BigDecimal base, BigDecimal percent) {
        return money(base.multiply(percent).divide(HUNDRED, 6, RoundingMode.HALF_UP));
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    public record CalculationResult(
            BigDecimal basicPay,
            BigDecimal hra,
            BigDecimal da,
            BigDecimal allowances,
            BigDecimal grossPay,
            BigDecimal lopAmount,
            BigDecimal pfWageUsed,
            BigDecimal employeePf,
            BigDecimal employeeEsi,
            BigDecimal professionalTax,
            BigDecimal tds,
            BigDecimal totalDeductions,
            BigDecimal employerPf,
            BigDecimal employerEsi,
            BigDecimal netPay
    ) {
        public BigDecimal employerTotal() {
            return employerPf.add(employerEsi).setScale(2, RoundingMode.HALF_UP);
        }
    }
}
