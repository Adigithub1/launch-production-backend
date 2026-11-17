package com.launch.interviewservice.dto.response;

import java.time.Instant;

public record InterviewResponse(Long sessionId, String status, Integer questionNumber, Integer maximumQuestions,
		String question, Integer overallScore, String feedback,
		String roundType, String difficulty, String projectTitle, Instant startedAt) {
}
