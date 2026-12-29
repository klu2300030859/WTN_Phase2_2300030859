package com.payroll;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.entity.*;
import com.payroll.repository.*;
import com.payroll.service.PayrollService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PayslipAndPdfTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PayrollService payrollService;
    @Autowired private PayslipRepository payslipRepository;
    @Autowired private PayrollRunRepository payrollRunRepository;
    @Autowired private SalaryStructureRepository salaryRepository;
    @Autowired private PayrollSettingsRepository settingsRepository;
    @Autowired private TaxSlabRepository taxSlabRepository;
    @Autowired private LeaveRequestRepository leaveRequestRepository;
    @Autowired private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired private LeaveTypeRepository leaveTypeRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String hrToken;
    private String emp1Token;
    private Long emp1PayslipId;
    private Long emp2PayslipId;

    @BeforeEach
    void setUp() throws Exception {
        payslipRepository.deleteAll();
        payrollRunRepository.deleteAll();
        salaryRepository.deleteAll();
        leaveRequestRepository.deleteAll();
        leaveBalanceRepository.deleteAll();
        leaveTypeRepository.deleteAll();
        attendanceRepository.deleteAll();
        employeeRepository.deleteAll();
        designationRepository.deleteAll();
        departmentRepository.deleteAll();
        settingsRepository.deleteAll();
        taxSlabRepository.deleteAll();
        userRepository.deleteAll();

        User hrUser = userRepository.save(new User("hr_s", "hr_s@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        User u1 = userRepository.save(new User("emp1_s", "emp1_s@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));
        User u2 = userRepository.save(new User("emp2_s", "emp2_s@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        Department dept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        Designation desig = designationRepository.save(new Designation(dept, "Software Engineer", "L1"));

        Employee e1 = saveEmp("EMP01", "Aarav", "Sharma", "aarav_s@demo.local", dept, desig, u1);
        Employee e2 = saveEmp("EMP02", "Sneha", "Patel", "sneha_s@demo.local", dept, desig, u2);
        saveSalary(e1, "20000", "8000", "2000", "5000");
        saveSalary(e2, "10000", "4000", "1500", "2500");

        settingsRepository.save(new PayrollSettings());
        var draft = payrollService.generateDraftRunInternal(2026, 11, hrUser);
        payrollService.finalizeRunInternal(draft.getId(), hrUser);

        var slips = payslipRepository.findByPayrollRunIdOrderByEmpCodeSnapshotAsc(draft.getId());
        emp1PayslipId = slips.get(0).getId();
        emp2PayslipId = slips.get(1).getId();

        hrToken = login("hr_s", "Pass@1234");
        emp1Token = login("emp1_s", "Pass@1234");
    }

    private Employee saveEmp(String code, String first, String last, String email, Department d, Designation g, User u) {
        Employee e = new Employee();
        e.setEmployeeCode(code);
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(email);
        e.setDateOfJoining(LocalDate.of(2024, 1, 1));
        e.setDepartment(d);
        e.setDesignation(g);
        e.setUser(u);
        return employeeRepository.save(e);
    }

    private void saveSalary(Employee e, String basic, String hra, String da, String allow) {
        SalaryStructure ss = new SalaryStructure();
        ss.setEmployee(e);
        ss.setBasicPay(new BigDecimal(basic));
        ss.setHra(new BigDecimal(hra));
        ss.setDa(new BigDecimal(da));
        ss.setAllowances(new BigDecimal(allow));
        ss.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        salaryRepository.save(ss);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void employeeDownloadsOwnPdfAndCannotAccessOtherEmployeesPayslip() throws Exception {
        // Employee sees only own payslip
        mockMvc.perform(get("/api/payslips/me").header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].empCode").value("EMP01"));

        // Download own PDF
        MvcResult pdfRes = mockMvc.perform(get("/api/payslips/" + emp1PayslipId + "/pdf")
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertTrue(pdfBytes.length > 500, "PDF should contain rendered content");
        assertTrue(header.startsWith("%PDF-"), "Output should be a valid PDF");

        // Blocked from other employee's payslip view, PDF download, and org list
        mockMvc.perform(get("/api/payslips/" + emp2PayslipId).header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payslips/" + emp2PayslipId + "/pdf").header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payslips").header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isForbidden());

        // HR can list and download any employee's PDF
        mockMvc.perform(get("/api/payslips").header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/payslips/" + emp2PayslipId + "/pdf").header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }
}
