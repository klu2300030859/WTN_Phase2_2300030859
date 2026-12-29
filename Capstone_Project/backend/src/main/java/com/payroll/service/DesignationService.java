package com.payroll.service;

import com.payroll.common.ConflictException;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.department.DesignationDto;
import com.payroll.dto.department.DesignationRequest;
import com.payroll.entity.Department;
import com.payroll.entity.Designation;
import com.payroll.repository.DesignationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DesignationService {

    private final DesignationRepository designationRepository;
    private final DepartmentService departmentService;

    public DesignationService(DesignationRepository designationRepository,
                              DepartmentService departmentService) {
        this.designationRepository = designationRepository;
        this.departmentService = departmentService;
    }

    @Transactional(readOnly = true)
    public List<DesignationDto> listDesignations(Long departmentId, Boolean active, String search) {
        String trimmed = (search == null || search.isBlank()) ? null : search.trim();
        return designationRepository.searchDesignations(departmentId, active, trimmed).stream()
                .map(DesignationDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesignationDto getDesignation(Long id) {
        return DesignationDto.from(findDesignation(id));
    }

    @Transactional
    public DesignationDto createDesignation(DesignationRequest request) {
        Department dept = departmentService.findDepartment(request.getDepartmentId());
        String title = request.getTitle().trim();

        if (designationRepository.existsByDepartmentIdAndTitleIgnoreCase(dept.getId(), title)) {
            throw new ConflictException("Designation '" + title + "' already exists in " + dept.getName() + ".");
        }

        Designation desig = new Designation(dept, title, trimOrNull(request.getLevel()));
        return DesignationDto.from(designationRepository.save(desig));
    }

    @Transactional
    public DesignationDto updateDesignation(Long id, DesignationRequest request) {
        Designation desig = findDesignation(id);
        Department dept = departmentService.findDepartment(request.getDepartmentId());
        String title = request.getTitle().trim();

        boolean sameDept = desig.getDepartment().getId().equals(dept.getId());
        boolean sameTitle = desig.getTitle().equalsIgnoreCase(title);
        if ((!sameDept || !sameTitle) && designationRepository.existsByDepartmentIdAndTitleIgnoreCase(dept.getId(), title)) {
            throw new ConflictException("Designation '" + title + "' already exists in " + dept.getName() + ".");
        }

        desig.setDepartment(dept);
        desig.setTitle(title);
        desig.setLevel(trimOrNull(request.getLevel()));
        return DesignationDto.from(designationRepository.save(desig));
    }

    @Transactional
    public DesignationDto toggleStatus(Long id, boolean active) {
        Designation desig = findDesignation(id);
        desig.setActive(active);
        return DesignationDto.from(designationRepository.save(desig));
    }

    public Designation findDesignation(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with id: " + id));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
