package com.proj.part2.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proj.part2.domain.UserAccount;
import com.proj.part2.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:login;MODE=MySQL",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.profiles.active=test"})
@AutoConfigureMockMvc
class LoginIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AccountRepository accounts;
    @Autowired BCryptPasswordEncoder passwords;

    @Test void authenticatesJsonLoginAndKeepsStaffPermissionsInSession() throws Exception {
        accounts.saveAndFlush(new UserAccount("staff@example.test", passwords.encode("mypassword"), "직원", "USER"));
        var session = new MockHttpSession();
        var csrf = mvc.perform(get("/api/auth/csrf").session(session)).andReturn().getResponse();
        var token = json.readTree(csrf.getContentAsByteArray()).get("token").asText();
        for (String password : new String[]{"incorrect", "mypassword"}) {
            var result = mvc.perform(post("/api/auth/login").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content(json.writeValueAsBytes(
                    Map.of("email", " STAFF@EXAMPLE.TEST ", "password", password))));
            if ("incorrect".equals(password)) {
                result.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
                mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
            } else {
                result.andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"))
                    .andExpect(jsonPath("$.password").doesNotExist());
            }
        }
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("staff@example.test"));
        mvc.perform(get("/api/admin/reservations").session(session)).andExpect(status().isForbidden());
    }
}
