package com.payroll.controller;

import com.payroll.dto.payroll.PayslipDto;
import com.payroll.service.PayslipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payslips")
@Tag(name = "Payslips", description = "View finalized payslips and download PDFs")
public class PayslipController {

    private final PayslipService payslipService;

    public PayslipController(PayslipService payslipService) {
        this.payslipService = payslipService;
    }

    @GetMapping("/me")
    @Operation(summary = "List logged-in employee's finalized payslips")
    public ResponseEntity<List<PayslipDto>> myPayslips() {
        return ResponseEntity.ok(payslipService.listMyPayslips());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List all finalized payslips with optional year/month filter (Admin/HR)")
    public ResponseEntity<List<PayslipDto>> listAll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return ResponseEntity.ok(payslipService.listAllFinalized(year, month));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a payslip by id (Employees can only access their own finalized payslips)")
    public ResponseEntity<PayslipDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(payslipService.getPayslipById(id));
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Download a payslip as PDF (Employees can only download their own finalized payslips)")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        PayslipService.PdfPayload payload = payslipService.downloadPdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(payload.filename()).build());
        return ResponseEntity.ok().headers(headers).body(payload.bytes());
    }
}
