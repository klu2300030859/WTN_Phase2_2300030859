package com.payroll.controller;

import com.payroll.dto.department.DesignationDto;
import com.payroll.dto.department.DesignationRequest;
import com.payroll.service.DesignationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/designations")
@Tag(name = "Designations", description = "Designation management per department (Admin write, HR read)")
public class DesignationController {

    private final DesignationService designationService;

    public DesignationController(DesignationService designationService) {
        this.designationService = designationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "List designations with optional department, active, and search filters")
    public ResponseEntity<List<DesignationDto>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(designationService.listDesignations(departmentId, active, search));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @Operation(summary = "Get a designation by id")
    public ResponseEntity<DesignationDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(designationService.getDesignation(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new designation")
    public ResponseEntity<DesignationDto> create(@Valid @RequestBody DesignationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(designationService.createDesignation(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a designation")
    public ResponseEntity<DesignationDto> update(@PathVariable Long id,
                                                 @Valid @RequestBody DesignationRequest request) {
        return ResponseEntity.ok(designationService.updateDesignation(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a designation")
    public ResponseEntity<DesignationDto> toggleStatus(@PathVariable Long id,
                                                       @RequestParam boolean active) {
        return ResponseEntity.ok(designationService.toggleStatus(id, active));
    }
}
