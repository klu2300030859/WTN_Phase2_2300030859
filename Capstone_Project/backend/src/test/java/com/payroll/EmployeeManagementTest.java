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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmployeeManagementTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private PayslipRepository payslipRepository;
    @Autowired private PayrollRunRepository payrollRunRepository;
    @Autowired private SalaryStructureRepository salaryRepository;
    @Autowired private LeaveRequestRepository leaveRequestRepository;
    @Autowired private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String hrToken;
    private String emp1Token;
    private User emp1User;
    private Department engDept;
    private Department hrDept;
    private Designation engDesig;
    private Designation hrDesig;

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

        userRepository.save(new User("admin_e", "admin_e@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        userRepository.save(new User("hr_e", "hr_e@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        emp1User = userRepository.save(new User("emp1_e", "emp1_e@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        engDept = departmentRepository.save(new Department("ENG", "Engineering", "Tech"));
        hrDept = departmentRepository.save(new Department("HR", "Human Resources", "People"));
        engDesig = designationRepository.save(new Designation(engDept, "Software Engineer", "L1"));
        hrDesig = designationRepository.save(new Designation(hrDept, "HR Executive", "L1"));

        adminToken = login("admin_e", "Pass@1234");
        hrToken = login("hr_e", "Pass@1234");
        emp1Token = login("emp1_e", "Pass@1234");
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

    private long createEmployee(String code, String first, String last, String email, Long deptId, Long desigId, Long userId) throws Exception {
        String userField = userId == null ? "null" : String.valueOf(userId);
        String body = """
                {
                  "employeeCode": "%s",
                  "firstName": "%s",
                  "lastName": "%s",
                  "email": "%s",
                  "dateOfJoining": "2024-01-15",
                  "gender": "MALE",
                  "departmentId": %d,
                  "designationId": %d,
                  "userId": %s,
                  "bankName": "HDFC Bank",
                  "bankAccountLast4": "1234"
                }
                """.formatted(code, first, last, email, deptId, desigId, userField);
        MvcResult res = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void hrCrudSearchFilterPaginateAndDeactivate() throws Exception {
        long e1 = createEmployee("EMP101", "Aarav", "Sharma", "aarav@demo.local", engDept.getId(), engDesig.getId(), emp1User.getId());
        createEmployee("EMP102", "Meera", "Joshi", "meera@demo.local", hrDept.getId(), hrDesig.getId(), null);

        // Search by name
        mockMvc.perform(get("/api/employees")
                        .param("search", "aarav")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].employeeCode").value("EMP101"));

        // Filter by department
        mockMvc.perform(get("/api/employees")
                        .param("departmentId", String.valueOf(hrDept.getId()))
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].employeeCode").value("EMP102"));

        // Deactivate
        mockMvc.perform(patch("/api/employees/" + e1 + "/status")
                        .param("status", "INACTIVE")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void rejectsMismatchedDepartmentAndDesignationAndDuplicateCode() throws Exception {
        String mismatched = """
                {
                  "employeeCode": "EMP201",
                  "firstName": "Test",
                  "lastName": "User",
                  "email": "test201@demo.local",
                  "dateOfJoining": "2024-02-01",
                  "departmentId": %d,
                  "designationId": %d
                }
                """.formatted(engDept.getId(), hrDesig.getId());
        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mismatched))
                .andExpect(status().isBadRequest());

        createEmployee("EMP202", "Rohan", "Kulkarni", "rohan@demo.local", engDept.getId(), engDesig.getId(), null);
        String dupCode = """
                {
                  "employeeCode": "emp202",
                  "firstName": "Other",
                  "lastName": "Person",
                  "email": "other@demo.local",
                  "dateOfJoining": "2024-02-01",
                  "departmentId": %d,
                  "designationId": %d
                }
                """.formatted(engDept.getId(), engDesig.getId());
        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupCode))
                .andExpect(status().isConflict());
    }

    @Test
    void employeeAccessesOnlyOwnRecordAndAdminIsReadOnly() throws Exception {
        long ownId = createEmployee("EMP301", "Aarav", "Sharma", "aarav301@demo.local", engDept.getId(), engDesig.getId(), emp1User.getId());
        long otherId = createEmployee("EMP302", "Sneha", "Patel", "sneha302@demo.local", hrDept.getId(), hrDesig.getId(), null);

        // Employee can read own profile
        mockMvc.perform(get("/api/employees/me").header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeCode").value("EMP301"));

        mockMvc.perform(get("/api/employees/" + ownId).header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk());

        // Employee blocked from reading someone else or listing all
        mockMvc.perform(get("/api/employees/" + otherId).header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/employees").header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isForbidden());

        // Admin can read directory, cannot create
        mockMvc.perform(get("/api/employees").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeCode": "EMP303",
                                  "firstName": "X",
                                  "lastName": "Y",
                                  "email": "xy@demo.local",
                                  "dateOfJoining": "2024-02-01",
                                  "departmentId": %d,
                                  "designationId": %d
                                }
                                """.formatted(engDept.getId(), engDesig.getId())))
                .andExpect(status().isForbidden());
    }
}
