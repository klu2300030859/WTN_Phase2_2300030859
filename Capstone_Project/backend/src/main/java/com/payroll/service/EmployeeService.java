package com.payroll.service;

import com.payroll.common.*;
import com.payroll.dto.employee.EmployeeDto;
import com.payroll.dto.employee.EmployeeRequest;
import com.payroll.entity.*;
import com.payroll.repository.EmployeeRepository;
import com.payroll.repository.UserRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;
    private final DesignationService designationService;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentService departmentService,
                           DesignationService designationService,
                           UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentService = departmentService;
        this.designationService = designationService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeDto> listEmployees(String search, Long departmentId, EmployeeStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String trimmed = (search == null || search.isBlank()) ? null : search.trim();
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "employeeCode"));
        Page<EmployeeDto> result = employeeRepository.searchEmployees(trimmed, departmentId, status, pageable)
                .map(EmployeeDto::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public EmployeeDto getEmployeeById(Long id) {
        Employee employee = findEmployeeWithDetails(id);
        enforceReadAccess(employee);
        return EmployeeDto.from(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeDto getMyProfile() {
        Employee employee = getCurrentEmployeeOrThrow();
        return EmployeeDto.from(employee);
    }

    @Transactional
    public EmployeeDto createEmployee(EmployeeRequest request) {
        String code = request.getEmployeeCode().trim().toUpperCase();
        String email = request.getEmail().trim().toLowerCase();

        if (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new ConflictException("Employee code '" + code + "' already exists.");
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Employee email '" + email + "' is already registered.");
        }

        Employee employee = new Employee();
        applyRequest(employee, request, code, email, null);
        employee.setStatus(request.getStatus() != null ? request.getStatus() : EmployeeStatus.ACTIVE);
        return EmployeeDto.from(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeDto updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = findEmployeeWithDetails(id);
        String code = request.getEmployeeCode().trim().toUpperCase();
        String email = request.getEmail().trim().toLowerCase();

        if (!employee.getEmployeeCode().equalsIgnoreCase(code) && employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new ConflictException("Employee code '" + code + "' already exists.");
        }
        if (!employee.getEmail().equalsIgnoreCase(email) && employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Employee email '" + email + "' is already registered.");
        }

        Long currentLinkedUserId = employee.getUser() != null ? employee.getUser().getId() : null;
        applyRequest(employee, request, code, email, currentLinkedUserId);
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        return EmployeeDto.from(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeDto updateStatus(Long id, EmployeeStatus status) {
        Employee employee = findEmployeeWithDetails(id);
        employee.setStatus(status);
        return EmployeeDto.from(employeeRepository.save(employee));
    }

    public Employee findEmployeeWithDetails(Long id) {
        return employeeRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
    }

    public Employee getCurrentEmployeeOrThrow() {
        Long userId = SecurityUtils.currentUserId();
        return employeeRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No employee profile is linked to your account."));
    }

    public void enforceReadAccess(Employee target) {
        if (SecurityUtils.hasRole(Role.EMPLOYEE)) {
            Long currentUserId = SecurityUtils.currentUserId();
            if (target.getUser() == null || !target.getUser().getId().equals(currentUserId)) {
                throw new ForbiddenOperationException("You can only view your own employee record.");
            }
        }
    }

    private void applyRequest(Employee employee, EmployeeRequest request, String code, String email, Long existingUserId) {
        Department dept = departmentService.findDepartment(request.getDepartmentId());
        Designation desig = designationService.findDesignation(request.getDesignationId());

        if (!desig.getDepartment().getId().equals(dept.getId())) {
            throw new BadRequestException("Selected designation does not belong to department '" + dept.getName() + "'.");
        }

        User linkedUser = null;
        if (request.getUserId() != null) {
            linkedUser = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found with id: " + request.getUserId()));
            boolean changingUser = existingUserId == null || !existingUserId.equals(linkedUser.getId());
            if (changingUser && employeeRepository.existsByUserId(linkedUser.getId())) {
                throw new ConflictException("User '" + linkedUser.getUsername() + "' is already linked to another employee.");
            }
        }

        employee.setEmployeeCode(code);
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(email);
        employee.setPhone(trimOrNull(request.getPhone()));
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setGender(request.getGender());
        employee.setAddress(trimOrNull(request.getAddress()));
        employee.setDepartment(dept);
        employee.setDesignation(desig);
        employee.setUser(linkedUser);
        employee.setBankName(trimOrNull(request.getBankName()));
        employee.setBankAccountLast4(trimOrNull(request.getBankAccountLast4()));
        employee.setPanMasked(trimOrNull(request.getPanMasked()));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
