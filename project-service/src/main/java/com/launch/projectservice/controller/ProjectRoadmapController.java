package com.launch.projectservice.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.launch.projectservice.dto.request.ProjectRoadmapDtos.ProgressRequest;
import com.launch.projectservice.dto.request.ProjectRoadmapDtos.ProjectPathResponse;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.SubmissionRequest;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.WorkspaceResponse;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.WorkspaceUpdate;
import com.launch.projectservice.service.ProjectExperienceService;
import com.launch.projectservice.service.ProjectSyncService;

@RestController
@RequestMapping("/api/project/students/{studentId}")
@CrossOrigin(origins = "http://localhost:5173")
public class ProjectRoadmapController {

    private final ProjectSyncService sync;
    private final ProjectExperienceService experience;

    public ProjectRoadmapController(ProjectSyncService sync, ProjectExperienceService experience) {
        this.sync = sync;
        this.experience = experience;
    }

    @PostMapping("/sync-roadmap")
    public ProjectPathResponse syncRoadmap(
            @PathVariable Long studentId,
            @RequestParam String roadmapKey) {

        System.out.println(
                "PROJECT SYNC -> studentId=" + studentId
                + ", roadmapKey=" + roadmapKey
        );

        return sync.sync(studentId, roadmapKey);
    }

    @GetMapping("/projects")
    public ProjectPathResponse projects(
            @PathVariable Long studentId,
            @RequestParam String roadmapKey) {

        System.out.println(
                "GET PROJECTS -> studentId=" + studentId
                + ", roadmapKey=" + roadmapKey
        );

        return sync.get(studentId, roadmapKey);
    }

    @PutMapping("/projects/{nodeKey}/progress")
    public ProjectPathResponse progress(
            @PathVariable Long studentId,
            @PathVariable String nodeKey,
            @RequestParam String roadmapKey,
            @RequestBody ProgressRequest request) {

        return sync.progress(
                studentId,
                roadmapKey,
                nodeKey,
                request
        );
    }

    @GetMapping("/projects/{nodeKey}/workspace")
    public WorkspaceResponse workspace(
            @PathVariable Long studentId,
            @PathVariable String nodeKey,
            @RequestParam String roadmapKey) {
        return experience.get(studentId, roadmapKey, nodeKey);
    }

    @PostMapping("/projects/{nodeKey}/start")
    public WorkspaceResponse start(
            @PathVariable Long studentId,
            @PathVariable String nodeKey,
            @RequestParam String roadmapKey) {
        return experience.start(studentId, roadmapKey, nodeKey);
    }

    @PutMapping("/projects/{nodeKey}/workspace")
    public WorkspaceResponse saveWorkspace(
            @PathVariable Long studentId,
            @PathVariable String nodeKey,
            @RequestParam String roadmapKey,
            @RequestBody WorkspaceUpdate request) {
        return experience.update(studentId, roadmapKey, nodeKey, request);
    }

    @PostMapping("/projects/{nodeKey}/submissions")
    public WorkspaceResponse submit(
            @PathVariable Long studentId,
            @PathVariable String nodeKey,
            @RequestParam String roadmapKey,
            @RequestBody SubmissionRequest request) {
        return experience.submit(studentId, roadmapKey, nodeKey, request);
    }
}