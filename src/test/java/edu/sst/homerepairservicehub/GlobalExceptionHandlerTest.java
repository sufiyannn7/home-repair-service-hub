package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.exception.GlobalExceptionHandler;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.standaloneSetup(new SimulatedFailureController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void catchAllReturnsSafe500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/test/boom"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void handleInvalidRequestReturns400() throws Exception {
        mockMvc.perform(get("/test/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid request state"))
                .andExpect(jsonPath("$.path").value("/test/invalid"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @RestController
    static class SimulatedFailureController {

        @GetMapping("/test/boom")
        String boom() {
            throw new RuntimeException("Simulated database connection drop");
        }

        @GetMapping("/test/invalid")
        String invalid() {
            throw new InvalidRequestException("Invalid request state");
        }
    }
}
