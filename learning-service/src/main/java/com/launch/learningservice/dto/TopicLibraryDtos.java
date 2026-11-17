package com.launch.learningservice.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public final class TopicLibraryDtos {
    private TopicLibraryDtos() {}

    public record Progress(String status, int percent, boolean needsReview, Long contentVersionId) {}
    public record Lesson(Long id, String stableKey, String title, int position, int estimatedMinutes,
            String reviewedNoteMarkdown, String sourcesMarkdown, OffsetDateTime lastReviewedAt) {}
    public record Resource(Long id, Long lessonId, String resourceType, String title, String provider,
            String externalId, String url, String language, Integer durationSeconds, boolean captions,
            boolean transcript, String requirement, String permission, String rightsNote,
            String availability, String playbackTracking, OffsetDateTime lastCheckedAt) {}
    public record Reading(Long id, Long lessonId, Long bookId, String bookTitle, String author, String edition,
            String language, String chapter, String pageRange, String importance, String accessType,
            String url, String rightsNote) {}
    public record Practice(Long id, Long lessonId, String type, String prompt, Map<String,Object> specification,
            String evaluationMethod, boolean required) {}
    public record TopicSummary(Long id, String slug, String subject, String title, String outcome, String level,
            int minutes, int version, List<String> prerequisites, List<String> formats, Progress progress,
            boolean bookmarked) {}
    public record TopicDetail(Long id, String slug, String subject, String title, String outcome, String level,
            int minutes, int version, String workflow, Map<String,Object> completionPolicy,
            List<String> prerequisites, List<Lesson> lessons, List<Resource> videos, List<Reading> readings,
            List<Practice> practice, Progress progress, boolean bookmarked, String myNote,
            Map<String,Object> resourceActivity) {}
    public record LearningPath(Long id, String slug, String title, String description, List<String> topicSlugs) {}
    public record ProgressRequest(String status, Integer percent, Boolean needsReview, Long contentVersion) {}
    public record ActivityRequest(Boolean reviewed, String label, Integer positionSeconds) {}
    public record NoteRequest(String content) {}
    public record BookmarkRequest(String targetType, String targetId, boolean saved) {}
    public record AttemptRequest(Long topicId, Long practiceId, String answer, String evaluationMethod,
            String evaluationLabel, String feedback, Double score) {}
    public record TopicDraftRequest(String slug, String subjectSlug, String title, String outcome, String level,
            Integer estimatedMinutes) {}
    public record DraftResult(Long topicId, Long versionId, String workflowState) {}
    public record WorkflowResult(Long versionId, String workflowState) {}
}
