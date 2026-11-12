package com.launch.projectservice.mapper;

import org.springframework.stereotype.Component;

import com.launch.projectservice.dto.request.ProjectRequest;
import com.launch.projectservice.dto.response.ProjectResponse;
import com.launch.projectservice.entity.Project;

@Component
public class ProjectMapper {

	public Project toEntity(ProjectRequest request) {

		Project project = new Project();

		project.setTitle(request.getTitle());
		project.setStream(request.getStream());
		project.setLevel(request.getLevel());
		project.setInstructions(request.getInstructions());
		project.setRubric(request.getRubric());
		project.setStatus(request.getStatus());

		/*
		 * These are generic CRUD projects. Roadmap-specific values are populated by
		 * ProjectSyncService.
		 */
		project.setProgress(0);

		return project;
	}

	public void update(Project project, ProjectRequest request) {

		project.setTitle(request.getTitle());
		project.setStream(request.getStream());
		project.setLevel(request.getLevel());
		project.setInstructions(request.getInstructions());
		project.setRubric(request.getRubric());
		project.setStatus(request.getStatus());
	}

	public ProjectResponse toResponse(Project project) {

		ProjectResponse response = new ProjectResponse();

		response.setId(project.getId());
		response.setStudentId(project.getStudentId());
		response.setStudentRoadmapId(project.getStudentRoadmapId());
		response.setRoadmapKey(project.getRoadmapKey());
		response.setNodeKey(project.getNodeKey());
		response.setTargetRole(project.getTargetRole());
		response.setTitle(project.getTitle());
		response.setStream(project.getStream());
		response.setLevel(project.getLevel());
		response.setInstructions(project.getInstructions());
		response.setRubric(project.getRubric());
		response.setStatus(project.getStatus());
		response.setSourceType(project.getSourceType());
		response.setSequenceNumber(project.getSequenceNumber());
		response.setProgress(project.getProgress());

		return response;
	}
}