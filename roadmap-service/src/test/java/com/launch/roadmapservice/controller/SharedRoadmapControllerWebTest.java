package com.launch.roadmapservice.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.launch.roadmapservice.config.CorsConfig;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Progress;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.RoadmapResponse;
import com.launch.roadmapservice.exception.GlobalExceptionHandler;
import com.launch.roadmapservice.service.SharedRoadmapService;

@WebMvcTest(controllers = SharedRoadmapController.class, properties = {
        "launch.frontend-origins=http://localhost:5173,http://172.20.10.7:5173"
})
@Import({ GlobalExceptionHandler.class, CorsConfig.class })
class SharedRoadmapControllerWebTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private SharedRoadmapService service;

    @Test
    void exactReportedUrlIsMappedToTheSharedRoadmapController() throws Exception {
        RoadmapResponse response = new RoadmapResponse(9L, 5L, "data-engineer", 1,
                "Data Engineer", "Data Engineer roadmap", new Progress(0, 0, 0),
                List.of(), null, List.of(), List.of(), "overview");
        when(service.get(5L, "data-engineer")).thenReturn(response);

        mvc.perform(get("/api/student/roadmap")
                .param("studentId", "5")
                .param("roadmapKey", "data-engineer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(5))
                .andExpect(jsonPath("$.roadmapKey").value("data-engineer"));

        verify(service).get(5L, "data-engineer");
    }

    @Test
    void missingStudentIdIsA400InsteadOfA500() throws Exception {
        mvc.perform(get("/api/student/roadmap").param("roadmapKey", "data-engineer"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unmappedApiPathIsA404InsteadOfThePreviouslyMasked500() throws Exception {
        mvc.perform(get("/api/student/not-a-roadmap"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void configuredLanFrontendOriginPassesCorsPreflight() throws Exception {
        mvc.perform(options("/api/student/roadmap")
                .header("Origin", "http://172.20.10.7:5173")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://172.20.10.7:5173"));
    }
}
