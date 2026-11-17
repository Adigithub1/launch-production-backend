package com.launch.roadmapservice.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.PreferenceRequest;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.PreferenceResponse;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.RoadmapResponse;
import com.launch.roadmapservice.service.SharedRoadmapService;

@RestController
@RequestMapping(value = "/api/student/roadmap", produces = MediaType.APPLICATION_JSON_VALUE)
public class SharedRoadmapController {
    private final SharedRoadmapService service;

    public SharedRoadmapController(SharedRoadmapService service) {
        this.service = service;
    }

    @GetMapping
    public RoadmapResponse get(
            @RequestHeader(value = "X-Student-Id", required = false) Long headerStudentId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String roadmapKey) {
        return service.get(resolveStudentId(headerStudentId, studentId), roadmapKey);
    }

    @PutMapping(value = "/preferences", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PreferenceResponse savePreference(
            @RequestHeader(value = "X-Student-Id", required = false) Long headerStudentId,
            @RequestParam(required = false) Long studentId,
            @RequestBody PreferenceRequest request) {
        return service.savePreference(resolveStudentId(headerStudentId, studentId), request.roadmapView());
    }

    private Long resolveStudentId(Long headerStudentId, Long queryStudentId) {
        Long resolved = headerStudentId != null ? headerStudentId : queryStudentId;
        if (resolved == null) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        return resolved;
    }
}
