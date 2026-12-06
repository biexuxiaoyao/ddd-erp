package com.example.erp.interfaces.web;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.ai.AiUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 接口层异常翻译：AI 不可用 503、AI 输出不合法 422（与领域异常 400 区分）。 */
class AiExceptionMappingTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void AI服务不可用返回503() throws Exception {
        mockMvc.perform(get("/test/ai-unavailable"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(-1));
    }

    @Test
    void AI输出不合法返回422() throws Exception {
        mockMvc.perform(get("/test/ai-invalid"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value(-1));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/ai-unavailable")
        void unavailable() {
            throw new AiUnavailableException("模型超时");
        }

        @GetMapping("/test/ai-invalid")
        void invalid() {
            throw new AiOutputInvalidException("返回的不是 JSON");
        }
    }
}
