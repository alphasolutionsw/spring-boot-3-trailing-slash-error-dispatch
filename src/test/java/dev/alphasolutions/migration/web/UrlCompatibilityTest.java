package dev.alphasolutions.migration.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UrlCompatibilityTest {

    @Autowired
    MockMvc mvc;

    @Test
    void pathWithoutTrailingSlashStillWorks() throws Exception {
        mvc.perform(get("/api/customers").with(httpBasic("user", "user-demo-pass")))
                .andExpect(status().isOk());
    }

    @Test
    void trailingSlashIsNow404NotASilentMatch() throws Exception {
        mvc.perform(get("/api/customers/").with(httpBasic("user", "user-demo-pass")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No static resource api/customers."));
    }

    @Test
    void unknownCustomerStillReturns404Problem() throws Exception {
        mvc.perform(get("/api/customers/99999").with(httpBasic("user", "user-demo-pass")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Customer not found"));
    }

    @Test
    void anonymousCallerIsStill401() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }
}
