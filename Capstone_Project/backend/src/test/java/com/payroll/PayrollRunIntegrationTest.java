package com.payroll;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.entity.*;
import com.payroll.repository.*;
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
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PayrollRunIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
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

    private String adminToken;
    private String hrToken;
    private String empToken;
    private Employee emp;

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

        userRepository.save(new User("admin_p", "admin_p@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        userRepository.save(new User("hr_p", "hr_p@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        User empUser = userRepository.save(new User("emp_p", "emp_p@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        Department dept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        Designation desig = designationRepository.save(new Designation(dept, "Software Engineer", "L1"));

        emp = new Employee();
        emp.setEmployeeCode("EMP001");
        emp.setFirstName("Aarav");
        emp.setLastName("Sharma");
        emp.setEmail("aarav_p@demo.local");
        emp.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp.setDepartment(dept);
        emp.setDesignation(desig);
        emp.setUser(empUser);
        emp = employeeRepository.save(emp);

        settingsRepository.save(new PayrollSettings());
        taxSlabRepository.save(new TaxSlab(TaxType.PT, BigDecimal.ZERO, new BigDecimal("15000.00"), TaxRateType.FLAT, new BigDecimal("150.00"), 1));
        taxSlabRepository.save(new TaxSlab(TaxType.PT, new BigDecimal("15000.01"), null, TaxRateType.FLAT, new BigDecimal("200.00"), 2));

        SalaryStructure ss = new SalaryStructure();
        ss.setEmployee(emp);
        ss.setBasicPay(new BigDecimal("25000.00"));
        ss.setHra(new BigDecimal("10000.00"));
        ss.setDa(new BigDecimal("2000.00"));
        ss.setAllowances(new BigDecimal("3000.00"));
        ss.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        salaryRepository.save(ss);

        adminToken = login("admin_p", "Pass@1234");
        hrToken = login("hr_p", "Pass@1234");
        empToken = login("emp_p", "Pass@1234");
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
    void duplicatePayrollBlockedAndFinalizedPayslipIsImmutable() throws Exception {
        // Generate draft payroll for Nov 2026
        MvcResult created = mockMvc.perform(post("/api/payroll/runs")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"month": 11, "year": 2026}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalEmployees").value(1))
                .andExpect(jsonPath("$.totalGross").value(40000.00))
                .andReturn();

        long runId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate run for same month/year -> 409 Conflict
        mockMvc.perform(post("/api/payroll/runs")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"month": 11, "year": 2026}
                                """))
                .andExpect(status().isConflict());

        // Finalize run
        mockMvc.perform(post("/api/payroll/runs/" + runId + "/finalize")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZED"));

        Payslip before = payslipRepository.findByPayrollRunIdOrderByEmpCodeSnapshotAsc(runId).get(0);
        BigDecimal frozenGross = before.getGrossPay();
        BigDecimal frozenPf = before.getEmployeePf();
        BigDecimal frozenNet = before.getNetPay();

        // Cannot delete finalized run -> 409
        mockMvc.perform(delete("/api/payroll/runs/" + runId)
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isConflict());

        // Now HR doubles salary and Admin changes PF ceiling to 30,000
        mockMvc.perform(put("/api/payroll/salaries/" + emp.getId())
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "basicPay": 50000.00,
                                  "hra": 20000.00,
                                  "da": 5000.00,
                                  "allowances": 10000.00,
                                  "effectiveFrom": "2026-12-01"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/payroll/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pfEmployeePercent": 15.00,
                                  "pfEmployerPercent": 15.00,
                                  "pfWageCeiling": 30000.00,
                                  "esiEmployeePercent": 1.00,
                                  "esiEmployerPercent": 4.00,
                                  "esiGrossCeiling": 25000.00,
                                  "standardDeductionAnnual": 50000.00,
                                  "workingDaysBasis": 0,
                                  "tdsEnabled": true
                                }
                                """))
                .andExpect(status().isOk());

        // Verify finalized Nov 2026 payslip did NOT change at all!
        Payslip after = payslipRepository.findByPayrollRunIdOrderByEmpCodeSnapshotAsc(runId).get(0);
        assertEquals(0, frozenGross.compareTo(after.getGrossPay()));
        assertEquals(0, frozenPf.compareTo(after.getEmployeePf()));
        assertEquals(0, frozenNet.compareTo(after.getNetPay()));
    }

    @Test
    void roleAccessEnforcedAcrossPayrollEndpoints() throws Exception {
        // Admin cannot generate payroll run -> 403
        mockMvc.perform(post("/api/payroll/runs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"month": 10, "year": 2026}
                                """))
                .andExpect(status().isForbidden());

        // HR cannot change payroll settings -> 403
        mockMvc.perform(put("/api/payroll/settings")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pfEmployeePercent": 12.00,
                                  "pfEmployerPercent": 12.00,
                                  "pfWageCeiling": 15000.00,
                                  "esiEmployeePercent": 0.75,
                                  "esiEmployerPercent": 3.25,
                                  "esiGrossCeiling": 21000.00,
                                  "standardDeductionAnnual": 50000.00,
                                  "workingDaysBasis": 0,
                                  "tdsEnabled": true
                                }
                                """))
                .andExpect(status().isForbidden());

        // Employee blocked from payroll runs and settings -> 403
        mockMvc.perform(get("/api/payroll/runs").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payroll/settings").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }
}
