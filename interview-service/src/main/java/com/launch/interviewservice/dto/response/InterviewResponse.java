package com.launch.interviewservice.dto.response;

public record InterviewResponse(Long sessionId, String status, Integer questionNumber, Integer maximumQuestions,
		String question, Integer overallScore, String feedback) {
}
