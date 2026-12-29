package com.payroll.service;

import com.payroll.common.ConflictException;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.department.DepartmentDto;
import com.payroll.dto.department.DepartmentRequest;
import com.payroll.entity.Department;
import com.payroll.repository.DepartmentRepository;
import com.payroll.repository.DesignationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;

    public DepartmentService(DepartmentRepository departmentRepository,
                             DesignationRepository designationRepository) {
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> listDepartments(String search, Boolean active) {
        String trimmed = (search == null || search.isBlank()) ? null : search.trim();
        return departmentRepository.searchDepartments(trimmed, active).stream()
                .map(d -> DepartmentDto.from(d, designationRepository.countByDepartmentId(d.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDto getDepartment(Long id) {
        Department dept = findDepartment(id);
        return DepartmentDto.from(dept, designationRepository.countByDepartmentId(dept.getId()));
    }

    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest request) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code '" + code + "' already exists.");
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name '" + name + "' already exists.");
        }

        Department dept = new Department(code, name, trimOrNull(request.getDescription()));
        Department saved = departmentRepository.save(dept);
        return DepartmentDto.from(saved, 0);
    }

    @Transactional
    public DepartmentDto updateDepartment(Long id, DepartmentRequest request) {
        Department dept = findDepartment(id);
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (!dept.getCode().equalsIgnoreCase(code) && departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code '" + code + "' already exists.");
        }
        if (!dept.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name '" + name + "' already exists.");
        }

        dept.setCode(code);
        dept.setName(name);
        dept.setDescription(trimOrNull(request.getDescription()));
        Department saved = departmentRepository.save(dept);
        return DepartmentDto.from(saved, designationRepository.countByDepartmentId(saved.getId()));
    }

    @Transactional
    public DepartmentDto toggleStatus(Long id, boolean active) {
        Department dept = findDepartment(id);
        dept.setActive(active);
        Department saved = departmentRepository.save(dept);
        return DepartmentDto.from(saved, designationRepository.countByDepartmentId(saved.getId()));
    }

    public Department findDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
