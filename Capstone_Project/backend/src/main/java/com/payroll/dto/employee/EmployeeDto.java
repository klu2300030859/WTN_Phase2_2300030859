package com.payroll.dto.employee;

import com.payroll.entity.Employee;
import com.payroll.entity.EmployeeStatus;
import com.payroll.entity.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class EmployeeDto {

    private Long id;
    private Long userId;
    private String username;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private LocalDate dateOfJoining;
    private Gender gender;
    private String address;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private Long designationId;
    private String designationTitle;
    private EmployeeStatus status;
    private String bankName;
    private String bankAccountLast4;
    private String panMasked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static EmployeeDto from(Employee e) {
        EmployeeDto dto = new EmployeeDto();
        dto.id = e.getId();
        if (e.getUser() != null) {
            dto.userId = e.getUser().getId();
            dto.username = e.getUser().getUsername();
        }
        dto.employeeCode = e.getEmployeeCode();
        dto.firstName = e.getFirstName();
        dto.lastName = e.getLastName();
        dto.fullName = e.getFullName();
        dto.email = e.getEmail();
        dto.phone = e.getPhone();
        dto.dateOfBirth = e.getDateOfBirth();
        dto.dateOfJoining = e.getDateOfJoining();
        dto.gender = e.getGender();
        dto.address = e.getAddress();
        dto.departmentId = e.getDepartment().getId();
        dto.departmentCode = e.getDepartment().getCode();
        dto.departmentName = e.getDepartment().getName();
        dto.designationId = e.getDesignation().getId();
        dto.designationTitle = e.getDesignation().getTitle();
        dto.status = e.getStatus();
        dto.bankName = e.getBankName();
        dto.bankAccountLast4 = e.getBankAccountLast4();
        dto.panMasked = e.getPanMasked();
        dto.createdAt = e.getCreatedAt();
        dto.updatedAt = e.getUpdatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public LocalDate getDateOfJoining() {
        return dateOfJoining;
    }

    public Gender getGender() {
        return gender;
    }

    public String getAddress() {
        return address;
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

    public Long getDesignationId() {
        return designationId;
    }

    public String getDesignationTitle() {
        return designationTitle;
    }

    public EmployeeStatus getStatus() {
        return status;
    }

    public String getBankName() {
        return bankName;
    }

    public String getBankAccountLast4() {
        return bankAccountLast4;
    }

    public String getPanMasked() {
        return panMasked;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
