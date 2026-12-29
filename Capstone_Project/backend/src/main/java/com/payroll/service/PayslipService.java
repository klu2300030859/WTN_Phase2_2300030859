package com.payroll.service;

import com.payroll.common.ForbiddenOperationException;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.payroll.PayslipDto;
import com.payroll.entity.Employee;
import com.payroll.entity.Payslip;
import com.payroll.entity.Role;
import com.payroll.repository.PayslipRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PayslipService {

    private final PayslipRepository payslipRepository;
    private final EmployeeService employeeService;
    private final PayslipPdfService pdfService;

    public PayslipService(PayslipRepository payslipRepository,
                          EmployeeService employeeService,
                          PayslipPdfService pdfService) {
        this.payslipRepository = payslipRepository;
        this.employeeService = employeeService;
        this.pdfService = pdfService;
    }

    @Transactional(readOnly = true)
    public List<PayslipDto> listMyPayslips() {
        Employee me = employeeService.getCurrentEmployeeOrThrow();
        return payslipRepository.findByEmployeeIdAndFinalizedTrueOrderByPayYearDescPayMonthDesc(me.getId()).stream()
                .map(PayslipDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayslipDto> listAllFinalized(Integer year, Integer month) {
        List<Payslip> list;
        if (year != null && month != null) {
            list = payslipRepository.findByPayYearAndPayMonthOrderByEmpCodeSnapshotAsc(year, month).stream()
                    .filter(Payslip::isFinalized)
                    .toList();
        } else {
            list = payslipRepository.findByFinalizedTrueOrderByPayYearDescPayMonthDescEmpCodeSnapshotAsc();
        }
        return list.stream().map(PayslipDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PayslipDto getPayslipById(Long id) {
        Payslip payslip = findAndAuthorize(id);
        return PayslipDto.from(payslip);
    }

    @Transactional(readOnly = true)
    public PdfPayload downloadPdf(Long id) {
        Payslip payslip = findAndAuthorize(id);
        String filename = String.format("payslip-%s-%d-%02d.pdf",
                payslip.getEmpCodeSnapshot(), payslip.getPayYear(), payslip.getPayMonth());
        byte[] bytes = pdfService.renderPayslipPdf(payslip);
        return new PdfPayload(filename, bytes);
    }

    private Payslip findAndAuthorize(Long id) {
        Payslip payslip = payslipRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found with id: " + id));

        if (SecurityUtils.hasRole(Role.EMPLOYEE)) {
            Long currentUserId = SecurityUtils.currentUserId();
            boolean isOwner = payslip.getEmployee().getUser() != null
                    && payslip.getEmployee().getUser().getId().equals(currentUserId);
            if (!isOwner || !payslip.isFinalized()) {
                throw new ForbiddenOperationException("You can only access your own finalized payslips.");
            }
        }
        return payslip;
    }

    public record PdfPayload(String filename, byte[] bytes) {
    }
}
