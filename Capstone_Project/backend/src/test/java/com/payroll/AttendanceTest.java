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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendanceTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PayslipRepository payslipRepository;
    @Autowired private PayrollRunRepository payrollRunRepository;
    @Autowired private SalaryStructureRepository salaryRepository;
    @Autowired private LeaveRequestRepository leaveRequestRepository;
    @Autowired private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String hrToken;
    private String empToken;
    private Employee emp1;
    private Employee emp2;

    @BeforeEach
    void setUp() throws Exception {
        payslipRepository.deleteAll();
        payrollRunRepository.deleteAll();
        salaryRepository.deleteAll();
        leaveRequestRepository.deleteAll();
        leaveBalanceRepository.deleteAll();
        attendanceRepository.deleteAll();
        employeeRepository.deleteAll();
        designationRepository.deleteAll();
        departmentRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(new User("admin_a", "admin_a@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        userRepository.save(new User("hr_a", "hr_a@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        User empUser = userRepository.save(new User("emp_a", "emp_a@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        Department dept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        Designation desig = designationRepository.save(new Designation(dept, "Software Engineer", "L1"));

        emp1 = new Employee();
        emp1.setEmployeeCode("EMP01");
        emp1.setFirstName("Aarav");
        emp1.setLastName("Sharma");
        emp1.setEmail("aarav_a@demo.local");
        emp1.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp1.setDepartment(dept);
        emp1.setDesignation(desig);
        emp1.setUser(empUser);
        emp1 = employeeRepository.save(emp1);

        emp2 = new Employee();
        emp2.setEmployeeCode("EMP02");
        emp2.setFirstName("Sneha");
        emp2.setLastName("Patel");
        emp2.setEmail("sneha_a@demo.local");
        emp2.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp2.setDepartment(dept);
        emp2.setDesignation(desig);
        emp2 = employeeRepository.save(emp2);

        adminToken = login("admin_a", "Pass@1234");
        hrToken = login("hr_a", "Pass@1234");
        empToken = login("emp_a", "Pass@1234");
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
    void hrMarksSingleAndBulkAndSummaryCalculatesEffectiveDays() throws Exception {
        // Day 1: Present
        mockMvc.perform(post("/api/attendance")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": %d,
                                  "attendanceDate": "2026-11-02",
                                  "status": "PRESENT",
                                  "checkIn": "09:30",
                                  "checkOut": "18:30"
                                }
                                """.formatted(emp1.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRESENT"));

        // Day 2: Bulk mark (emp1 HALF_DAY, emp2 ABSENT)
        mockMvc.perform(post("/api/attendance/bulk")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attendanceDate": "2026-11-03",
                                  "entries": [
                                    {"employeeId": %d, "status": "HALF_DAY", "checkIn": "09:30", "checkOut": "13:30"},
                                    {"employeeId": %d, "status": "ABSENT", "remarks": "Uninformed"}
                                  ]
                                }
                                """.formatted(emp1.getId(), emp2.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Update Day 2 checkOut before checkIn -> 400
        mockMvc.perform(post("/api/attendance")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": %d,
                                  "attendanceDate": "2026-11-04",
                                  "status": "PRESENT",
                                  "checkIn": "18:00",
                                  "checkOut": "09:00"
                                }
                                """.formatted(emp1.getId())))
                .andExpect(status().isBadRequest());

        // Monthly summary for emp1: 1 PRESENT + 1 HALF_DAY = 1.5 effective present
        mockMvc.perform(get("/api/attendance/summary/me")
                        .param("year", "2026")
                        .param("month", "11")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presentDays").value(1))
                .andExpect(jsonPath("$.halfDays").value(1))
                .andExpect(jsonPath("$.effectivePresentDays").value(1.5));
    }

    @Test
    void accessRulesBlockAdminWriteAndEmployeeCrossAccess() throws Exception {
        mockMvc.perform(post("/api/attendance")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeId": %d, "attendanceDate": "2026-11-02", "status": "PRESENT"}
                                """.formatted(emp1.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/attendance/daily")
                        .param("date", "2026-11-02")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/attendance/employee/" + emp2.getId())
                        .param("year", "2026")
                        .param("month", "11")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/attendance/employee/" + emp1.getId())
                        .param("year", "2026")
                        .param("month", "11")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk());
    }
}
