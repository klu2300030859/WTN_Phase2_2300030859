package com.payroll;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.entity.Role;
import com.payroll.entity.User;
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
class DepartmentAndDesignationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired private PayslipRepository payslipRepository;
    @Autowired private PayrollRunRepository payrollRunRepository;
    @Autowired private SalaryStructureRepository salaryRepository;
    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private LeaveBalanceRepository leaveBalanceRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DesignationRepository designationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String hrToken;
    private String empToken;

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

        userRepository.save(new User("admin_d", "admin_d@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        userRepository.save(new User("hr_d", "hr_d@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        userRepository.save(new User("emp_d", "emp_d@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));

        adminToken = login("admin_d", "Pass@1234");
        hrToken = login("hr_d", "Pass@1234");
        empToken = login("emp_d", "Pass@1234");
    }

    private String login(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void adminCrudDepartmentAndDuplicateBlocked() throws Exception {
        String createBody = """
                {"code":"eng","name":"Engineering","description":"Product engineering"}
                """;
        MvcResult created = mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ENG"))
                .andExpect(jsonPath("$.name").value("Engineering"))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate code/name blocked
        mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict());

        // Toggle inactive
        mockMvc.perform(patch("/api/departments/" + id + "/status")
                        .param("active", "false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void designationUniquenessIsScopedPerDepartment() throws Exception {
        long engId = createDepartment("ENG", "Engineering");
        long finId = createDepartment("FIN", "Finance");

        String engLead = """
                {"departmentId": %d, "title": "Team Lead", "level": "L3"}
                """.formatted(engId);
        mockMvc.perform(post("/api/designations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(engLead))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentCode").value("ENG"));

        // Duplicate in same department -> 409
        mockMvc.perform(post("/api/designations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(engLead))
                .andExpect(status().isConflict());

        // Same title in different department -> 201
        String finLead = """
                {"departmentId": %d, "title": "Team Lead", "level": "L3"}
                """.formatted(finId);
        mockMvc.perform(post("/api/designations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(finLead))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentCode").value("FIN"));
    }

    @Test
    void hrCanReadOnlyAndEmployeeIsBlocked() throws Exception {
        createDepartment("HR", "Human Resources");

        mockMvc.perform(get("/api/departments").header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/designations").header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"OPS","name":"Operations","description":"Ops"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/departments").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    private long createDepartment(String code, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"%s"}
                                """.formatted(code, name)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
