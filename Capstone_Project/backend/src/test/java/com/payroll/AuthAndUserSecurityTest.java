package com.payroll;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payroll.entity.Role;
import com.payroll.entity.User;
import com.payroll.repository.AttendanceRepository;
import com.payroll.repository.EmployeeRepository;
import com.payroll.repository.LeaveBalanceRepository;
import com.payroll.repository.LeaveRequestRepository;
import com.payroll.repository.PayrollRunRepository;
import com.payroll.repository.PayslipRepository;
import com.payroll.repository.SalaryStructureRepository;
import com.payroll.repository.UserRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUserSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User adminUser;
    private User hrUser;
    private User employeeUser;

    @BeforeEach
    void setUp() {
        payslipRepository.deleteAll();
        payrollRunRepository.deleteAll();
        salaryRepository.deleteAll();
        leaveRequestRepository.deleteAll();
        leaveBalanceRepository.deleteAll();
        attendanceRepository.deleteAll();
        employeeRepository.deleteAll();
        userRepository.deleteAll();
        adminUser = userRepository.save(new User("admin_t", "admin_t@demo.local", passwordEncoder.encode("Pass@1234"), Role.ADMIN));
        hrUser = userRepository.save(new User("hr_t", "hr_t@demo.local", passwordEncoder.encode("Pass@1234"), Role.HR));
        employeeUser = userRepository.save(new User("emp_t", "emp_t@demo.local", passwordEncoder.encode("Pass@1234"), Role.EMPLOYEE));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload(username, password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void protectedEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginFailsWithWrongPassword() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload("admin_t", "Wrong@999"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password."));
    }

    @Test
    void deactivatedUserCannotLogin() throws Exception {
        employeeUser.setActive(false);
        userRepository.save(employeeUser);

        String body = objectMapper.writeValueAsString(new LoginPayload("emp_t", "Pass@1234"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanManageUsersAndPasswordIsHashed() throws Exception {
        String token = loginAndGetToken("admin_t", "Pass@1234");

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        String createBody = """
                {
                  "username": "new_emp",
                  "email": "new_emp@demo.local",
                  "password": "StrongPassword!1",
                  "role": "EMPLOYEE"
                }
                """;
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("new_emp"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User saved = userRepository.findByUsername("new_emp").orElseThrow();
        assertNotEquals("StrongPassword!1", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPassword!1", saved.getPasswordHash()));

        // Duplicate username should return 409 Conflict
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict());
    }

    @Test
    void hrAndEmployeeCannotAccessUserManagement() throws Exception {
        String hrToken = loginAndGetToken("hr_t", "Pass@1234");
        String empToken = loginAndGetToken("emp_t", "Pass@1234");

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotDeactivateSelf() throws Exception {
        String token = loginAndGetToken("admin_t", "Pass@1234");

        mockMvc.perform(patch("/api/users/" + adminUser.getId() + "/status")
                        .param("active", "false")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    private record LoginPayload(String username, String password) {
    }
}
