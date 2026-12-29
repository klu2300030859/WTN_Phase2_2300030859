package com.payroll.dto.department;

import com.payroll.entity.Department;

import java.time.LocalDateTime;

public class DepartmentDto {

    private Long id;
    private String code;
    private String name;
    private String description;
    private boolean active;
    private long designationCount;
    private LocalDateTime createdAt;

    public DepartmentDto() {
    }

    public static DepartmentDto from(Department dept, long designationCount) {
        DepartmentDto dto = new DepartmentDto();
        dto.id = dept.getId();
        dto.code = dept.getCode();
        dto.name = dept.getName();
        dto.description = dept.getDescription();
        dto.active = dept.isActive();
        dto.designationCount = designationCount;
        dto.createdAt = dept.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public long getDesignationCount() {
        return designationCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
