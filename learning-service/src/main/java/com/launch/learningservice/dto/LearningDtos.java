package com.launch.learningservice.dto;

import java.util.List;

/**
 * Replaces the existing LearningDtos.java. Unchanged: RoadmapGraph,
 * RoadmapNode, RoadmapEdge, CourseResponse, LearningPathResponse,
 * ProgressRequest, AiRequest. Changed: TopicResponse (books, studentNotes),
 * VideoResponse (+transcriptIndexed), AiResponse (+sources). New: BookResponse,
 * SourceRef, ChatTurn, AiStreamRequest, NoteRequest, NoteResponse,
 * ResourceImportRequest, ImportResult, ResourceAdminView.
 */
public final class LearningDtos {

	private LearningDtos() {
	}

	public record RoadmapGraph(Long studentRoadmapId, Long studentId, String roadmapKey, String targetRole,
			String label, Integer overallProgress, List<RoadmapNode> nodes, List<RoadmapEdge> edges) {
	}

	public record RoadmapNode(String nodeKey, String title, String description, String nodeType, String phaseTitle,
			Integer positionX, Integer positionY, Integer width, Integer height, Boolean clickable, Boolean optional,
			String status) {
	}

	public record RoadmapEdge(String edgeKey, String sourceNodeKey, String targetNodeKey) {
	}

	public record CourseResponse(Long id, String nodeKey, String title, String category, String difficulty,
			Integer durationMinutes, Integer sequenceNumber, Integer progress, String status, String sourceType) {
	}

	public record LearningPathResponse(Long studentId, Long studentRoadmapId, String roadmapKey, String targetRole,
			Integer overallProgress, List<CourseResponse> courses) {
	}

	public record TopicResponse(String nodeKey, String title, String overview, List<String> learningOutcomes,
			String contentMarkdown, List<VideoResponse> videos, List<BookResponse> books, String studentNotes) {
	}

	/**
	 * transcriptIndexed = the AI tutor can answer from this video (and cite
	 * timestamps).
	 */
	public record VideoResponse(Long id, String title, String provider, String sourceType, String url,
			Integer durationMinutes, Boolean transcriptIndexed) {
	}

	/**
	 * hosted = PDF stored by LAUNCH (url is a relative /api path); indexed = the AI
	 * tutor can answer from it.
	 */
	public record BookResponse(Long id, String title, String provider, String type, String url, Boolean hosted,
			Boolean indexed) {
	}

	public record ProgressRequest(Integer progress, Boolean quizPassed) {
	}

	public record AiRequest(String question) {
	}

	/** One cited passage. index matches the [n] markers in the answer. */
	public record SourceRef(Integer index, Long resourceId, String type, String title, String url, Integer page,
			Integer startSeconds) {
	}

	public record AiResponse(String answer, List<String> followUpQuestions, List<SourceRef> sources) {
	}

	/** role: "user" or "model" ("ai" is accepted as an alias for "model"). */
	public record ChatTurn(String role, String text) {
	}

	public record AiStreamRequest(String question, List<ChatTurn> history) {
	}

	public record NoteRequest(String content) {
	}

	public record NoteResponse(String content) {
	}

	/**
	 * roadmapKey blank or "*" = shared by every roadmap. type:
	 * VIDEO|BOOK|PDF|ARTICLE|NOTE|OVERVIEW
	 */
	public record ResourceImportRequest(String roadmapKey, String nodeKey, String type, String title, String provider,
			String url, Integer durationMinutes, Integer sortOrder, String content) {
	}

	public record ImportResult(int created, int updated) {
	}

	public record ResourceAdminView(Long id, String roadmapKey, String nodeKey, String type, String title,
			String provider, String url, Integer sortOrder, Boolean approved, Long chunks) {
	}
}
