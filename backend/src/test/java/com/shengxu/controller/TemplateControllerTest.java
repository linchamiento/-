package com.shengxu.controller;

import com.shengxu.config.GlobalExceptionHandler;
import com.shengxu.service.InspirationTemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TemplateControllerTest {
    private MockMvc mvc;
    private InspirationTemplateService service;

    @BeforeEach
    void setUp() {
        service = mock(InspirationTemplateService.class);
        mvc = MockMvcBuilders.standaloneSetup(new TemplateController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void builtinTemplatesRemainBackwardCompatible() throws Exception {
        mvc.perform(get("/api/v1/templates")).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(6))
                .andExpect(jsonPath("$.data[0].title").isString())
                .andExpect(jsonPath("$.data[0].prompt").isString())
                .andExpect(jsonPath("$.data[0].style").value("Pop"))
                .andExpect(jsonPath("$.data[0].mood").isString());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsBlankAndOversizedFieldsBeforeServiceRuns() throws Exception {
        for (String title : new String[]{" ", "x".repeat(81)}) {
            String body = "{\"title\":\"" + title + "\",\"prompt\":\"Idea\",\"style\":\"Pop\",\"mood\":\"Happy\",\"model\":\"suno-v6\"}";
            mvc.perform(post("/api/v1/templates/mine").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        }
        mvc.perform(post("/api/v1/templates/mine").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Idea\",\"prompt\":\"" + "x".repeat(2001) + "\",\"style\":\"Pop\",\"mood\":\"Happy\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
