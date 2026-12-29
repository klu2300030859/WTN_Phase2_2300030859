package com.payroll.controller;

import com.payroll.dto.payroll.PayrollSettingsDto;
import com.payroll.dto.payroll.TaxSlabDto;
import com.payroll.entity.TaxType;
import com.payroll.service.PayrollSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll/settings")
@Tag(name = "Payroll Settings", description = "Configurable PF, ESI, PT, TDS rules and slabs (Admin write, HR read)")
public class PayrollSettingsController {

    private final PayrollSettingsService settingsService;

    public PayrollSettingsController(PayrollSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Get current payroll settings")
    public ResponseEntity<PayrollSettingsDto> getSettings() {
        return ResponseEntity.ok(settingsService.getSettings());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update payroll settings (Admin only)")
    public ResponseEntity<PayrollSettingsDto> updateSettings(@Valid @RequestBody PayrollSettingsDto dto) {
        return ResponseEntity.ok(settingsService.updateSettings(dto));
    }

    @GetMapping("/slabs")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List PT and TDS tax slabs")
    public ResponseEntity<List<TaxSlabDto>> listSlabs() {
        return ResponseEntity.ok(settingsService.listSlabs());
    }

    @PutMapping("/slabs/{taxType}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace slabs for a tax type: PT or TDS (Admin only)")
    public ResponseEntity<List<TaxSlabDto>> replaceSlabs(@PathVariable TaxType taxType,
                                                         @Valid @RequestBody List<TaxSlabDto> slabs) {
        return ResponseEntity.ok(settingsService.replaceSlabs(taxType, slabs));
    }
}
