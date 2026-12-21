package dev.alphasolutions.migration.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiTest {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Autowired
    MockMvc mvc;

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createThenFetchCustomer() throws Exception {
        String location = mvc.perform(post("/api/customers")
                        .with(httpBasic("user", "user-demo-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Ada Lovelace", "email": "ada@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location).with(httpBasic("user", "user-demo-pass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@example.com"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void invalidBodyReturnsProblemDetailWithFieldErrors() throws Exception {
        mvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "not-an-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("name is required"))
                .andExpect(jsonPath("$.errors.email").value("email must be a valid address"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void unknownCustomerReturns404ProblemDetail() throws Exception {
        mvc.perform(get("/api/customers/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Customer not found"))
                .andExpect(jsonPath("$.type").value("https://example.com/problems/customer-not-found"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void duplicateEmailReturns409() throws Exception {
        String body = """
                {"name": "Grace Hopper", "email": "grace@example.com"}
                """;
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    @WithMockUser(roles = "USER")
    void plainUserCannotDelete() throws Exception {
        mvc.perform(delete("/api/customers/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDelete() throws Exception {
        String location = mvc.perform(post("/api/customers")
                        .with(httpBasic("admin", "admin-demo-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Linus T", "email": "linus@example.com"}
                                """))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(delete(location).with(httpBasic("admin", "admin-demo-pass")))
                .andExpect(status().isNoContent());
        mvc.perform(get(location).with(httpBasic("admin", "admin-demo-pass")))
                .andExpect(status().isNotFound());
    }
}
