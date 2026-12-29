package com.wtn.student;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
@SpringBootTest @AutoConfigureMockMvc
class StudentApiTest {
  @Autowired MockMvc mvc;
  @Test void createsStudent() throws Exception {
    mvc.perform(post("/students").contentType("application/json")
      .content("{\"studentName\":\"Ravi\",\"department\":\"CSE\",\"email\":\"ravi@example.com\",\"marks\":75}"))
      .andExpect(status().isCreated()).andExpect(jsonPath("$.studentName").value("Ravi"));
  }
  @Test void rejectsBadMarks() throws Exception {
    mvc.perform(post("/students").contentType("application/json")
      .content("{\"studentName\":\"A\",\"department\":\"CSE\",\"email\":\"a@example.com\",\"marks\":150}"))
      .andExpect(status().isBadRequest());
  }
}
