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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportsTest {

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

    private String adminToken;
    private String empToken;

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

        userRepository.save(new User("admin_r", "admin_r@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        User hrUser = userRepository.save(new User("hr_r", "hr_r@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        userRepository.save(new User("emp_r", "emp_r@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        Department dept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        Designation desig = designationRepository.save(new Designation(dept, "Software Engineer", "L1"));

        Employee emp = new Employee();
        emp.setEmployeeCode("EMP01");
        emp.setFirstName("Aarav");
        emp.setLastName("Sharma");
        emp.setEmail("aarav_r@demo.local");
        emp.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp.setDepartment(dept);
        emp.setDesignation(desig);
        emp = employeeRepository.save(emp);

        SalaryStructure ss = new SalaryStructure();
        ss.setEmployee(emp);
        ss.setBasicPay(new BigDecimal("20000"));
        ss.setHra(new BigDecimal("8000"));
        ss.setDa(new BigDecimal("2000"));
        ss.setAllowances(new BigDecimal("5000"));
        ss.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        salaryRepository.save(ss);

        settingsRepository.save(new PayrollSettings());
        var draft = payrollService.generateDraftRunInternal(2026, 11, hrUser);
        payrollService.finalizeRunInternal(draft.getId(), hrUser);

        adminToken = login("admin_r", "Pass@1234");
        empToken = login("emp_r", "Pass@1234");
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
    void adminExportsCsvReportsAndEmployeeIsBlocked() throws Exception {
        MvcResult empCsv = mockMvc.perform(get("/api/reports/employees/csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")))
                .andReturn();
        String empText = empCsv.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(empText.startsWith("Employee Code,Full Name"));
        assertTrue(empText.contains("EMP01,Aarav Sharma"));

        MvcResult payCsv = mockMvc.perform(get("/api/reports/payroll/csv")
                        .param("year", "2026")
                        .param("month", "11")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")))
                .andReturn();
        String payText = payCsv.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(payText.contains("Gross Pay"));
        assertTrue(payText.contains("35000.00"));

        mockMvc.perform(get("/api/reports/employees/csv").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/payroll/csv").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }
}
