package com.launch.interviewservice.dto.request;

public record StartInterviewRequest(Long studentId, String roadmapKey, String targetRole, String interviewType,
		String difficulty, String language, Integer maximumQuestions,
		Long projectId, String projectTitle, String projectEvidenceSummary) {
}
