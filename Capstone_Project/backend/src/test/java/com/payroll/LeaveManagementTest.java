package com.payroll;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.entity.*;
import com.payroll.repository.*;
import com.payroll.service.LeaveService;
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
class LeaveManagementTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private LeaveService leaveService;
    @Autowired private PayslipRepository payslipRepository;
    @Autowired private PayrollRunRepository payrollRunRepository;
    @Autowired private SalaryStructureRepository salaryRepository;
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
    private String emp2Token;
    private Employee emp1;
    private LeaveType cl;
    private LeaveType lop;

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
        userRepository.deleteAll();

        userRepository.save(new User("hr_l", "hr_l@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        User u1 = userRepository.save(new User("emp1_l", "emp1_l@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));
        User u2 = userRepository.save(new User("emp2_l", "emp2_l@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        Department dept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        Designation desig = designationRepository.save(new Designation(dept, "Software Engineer", "L1"));

        emp1 = new Employee();
        emp1.setEmployeeCode("EMP01");
        emp1.setFirstName("Aarav");
        emp1.setLastName("Sharma");
        emp1.setEmail("aarav_l@demo.local");
        emp1.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp1.setDepartment(dept);
        emp1.setDesignation(desig);
        emp1.setUser(u1);
        emp1 = employeeRepository.save(emp1);

        Employee emp2 = new Employee();
        emp2.setEmployeeCode("EMP02");
        emp2.setFirstName("Sneha");
        emp2.setLastName("Patel");
        emp2.setEmail("sneha_l@demo.local");
        emp2.setDateOfJoining(LocalDate.of(2024, 1, 1));
        emp2.setDepartment(dept);
        emp2.setDesignation(desig);
        emp2.setUser(u2);
        employeeRepository.save(emp2);

        cl = leaveTypeRepository.save(new LeaveType("CL", "Casual Leave", true, new BigDecimal("3.0")));
        lop = leaveTypeRepository.save(new LeaveType("LOP", "Loss of Pay", false, BigDecimal.ZERO));

        hrToken = login("hr_l", "Pass@1234");
        emp1Token = login("emp1_l", "Pass@1234");
        emp2Token = login("emp2_l", "Pass@1234");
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
    void applyApproveDeductsBalanceAndBlocksOverlap() throws Exception {
        // Apply 2 days of CL (quota is 3)
        MvcResult res = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "leaveTypeId": %d,
                                  "startDate": "2026-11-10",
                                  "endDate": "2026-11-11",
                                  "reason": "Family event"
                                }
                                """.formatted(cl.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalDays").value(2.0))
                .andReturn();

        long reqId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        // Overlapping leave blocked -> 409
        mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "leaveTypeId": %d,
                                  "startDate": "2026-11-11",
                                  "endDate": "2026-11-12",
                                  "reason": "Overlap test"
                                }
                                """.formatted(cl.getId())))
                .andExpect(status().isConflict());

        // Employee cannot approve or cancel someone else's leave
        mockMvc.perform(post("/api/leaves/" + reqId + "/review")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approve": true, "comment": "Self approve"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/leaves/" + reqId + "/cancel")
                        .header("Authorization", "Bearer " + emp2Token))
                .andExpect(status().isForbidden());

        // HR approves -> balance becomes 1.0 remaining
        mockMvc.perform(post("/api/leaves/" + reqId + "/review")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approve": true, "comment": "Approved"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/leaves/balances/me")
                        .param("year", "2026")
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usedDays").value(2.0))
                .andExpect(jsonPath("$[0].availableDays").value(1.0));

        // Requesting 2 more paid days fails (only 1.0 left) -> 400
        mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "leaveTypeId": %d,
                                  "startDate": "2026-11-20",
                                  "endDate": "2026-11-21",
                                  "reason": "Exceeds quota"
                                }
                                """.formatted(cl.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unpaidLopCrossMonthOverlapCalculatesExactDays() throws Exception {
        // Cross-month LOP: Nov 29 - Dec 2 (2 days in Nov, 2 days in Dec)
        MvcResult res = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "leaveTypeId": %d,
                                  "startDate": "2026-11-29",
                                  "endDate": "2026-12-02",
                                  "reason": "Extended unpaid travel"
                                }
                                """.formatted(lop.getId())))
                .andExpect(status().isCreated())
                .andReturn();

        long reqId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/leaves/" + reqId + "/review")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approve": true, "comment": "Approved as LOP"}
                                """))
                .andExpect(status().isOk());

        assertEquals(0, new BigDecimal("2.0").compareTo(leaveService.calculateUnpaidLeaveDays(emp1.getId(), 2026, 11)));
        assertEquals(0, new BigDecimal("2.0").compareTo(leaveService.calculateUnpaidLeaveDays(emp1.getId(), 2026, 12)));
        assertEquals(0, BigDecimal.ZERO.compareTo(leaveService.calculateUnpaidLeaveDays(emp1.getId(), 2026, 10)));
    }
}
