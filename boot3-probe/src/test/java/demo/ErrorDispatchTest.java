package demo;

import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorDispatchTest {

    @Autowired
    MockMvc mvc;

    @Test
    void unmappedPathIsResolvedInsideMvcWithoutAnErrorDispatch() throws Exception {
        mvc.perform(get("/public/nope"))
                .andExpect(status().isNotFound())
                .andExpect(forwardedUrl(null))
                .andDo(r -> System.out.println("MOCKMVC body=[" + r.getResponse().getContentAsString() + "] err=" + r.getResponse().getErrorMessage() + " fwd=" + r.getResponse().getForwardedUrl()));
    }

    @Test
    void sendErrorResultsAreOnlyVisibleWhenTheErrorDispatchIsReplayed() throws Exception {
        mvc.perform(get("/public/missing")).andDo(r -> System.out.println("MISSING body=[" + r.getResponse().getContentAsString() + "] err=" + r.getResponse().getErrorMessage()));
        MvcResult first = mvc.perform(get("/public/missing"))
                .andExpect(status().isNotFound())
                .andReturn();

        mvc.perform(get("/error")
                        .with(request -> { request.setDispatcherType(DispatcherType.ERROR); return request; })
                        .requestAttr("jakarta.servlet.error.status_code", 404)
                        .requestAttr("jakarta.servlet.error.request_uri", "/public/missing"))
                .andDo(r -> System.out.println("ERRDISPATCH status=" + r.getResponse().getStatus() + " body=[" + r.getResponse().getContentAsString() + "]"));
    }
}
