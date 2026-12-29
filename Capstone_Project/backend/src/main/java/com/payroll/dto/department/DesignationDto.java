package com.payroll.dto.department;

import com.payroll.entity.Designation;

import java.time.LocalDateTime;

public class DesignationDto {

    private Long id;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private String title;
    private String level;
    private boolean active;
    private LocalDateTime createdAt;

    public DesignationDto() {
    }

    public static DesignationDto from(Designation desig) {
        DesignationDto dto = new DesignationDto();
        dto.id = desig.getId();
        dto.departmentId = desig.getDepartment().getId();
        dto.departmentCode = desig.getDepartment().getCode();
        dto.departmentName = desig.getDepartment().getName();
        dto.title = desig.getTitle();
        dto.level = desig.getLevel();
        dto.active = desig.isActive();
        dto.createdAt = desig.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public String getTitle() {
        return title;
    }

    public String getLevel() {
        return level;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
