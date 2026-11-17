package com.launch.projectservice.dto.request;

import java.time.Instant;
import java.util.List;

public final class ProjectExperienceDtos {
    private ProjectExperienceDtos() {}

    public record Overview(String problem, String audience, String stack,
            List<String> prerequisites, List<String> deviceRequirements,
            String estimatedEffort, List<String> deliverables, String privacyNotice) {}

    public record Milestone(String key, String title, String outcome, String estimatedSession,
            List<String> acceptanceCriteria, String linkedLesson, List<String> hints,
            String nextAction, boolean completed) {}

    public record ReviewCriterion(String key, String label, boolean passed, String feedback) {}

    public record Submission(String repositoryUrl, boolean privateRepository, String commitReference,
            String demoEvidence, String readmeEvidence, String testsSummary, String explanation,
            String aiUseDisclosure, boolean secretCheckConfirmed, Integer version,
            Instant submittedAt, Instant reviewedAt, List<ReviewCriterion> criteria) {}

    public record WorkspaceResponse(Long projectId, Long studentId, String roadmapKey, String nodeKey,
            String title, String targetRole, String level, String status, Integer progress,
            boolean setupPassed, String notes, String lastVisitedTask, Overview overview,
            List<Milestone> milestones, Submission submission, String reviewFeedback) {}

    public record WorkspaceUpdate(Boolean setupPassed, List<String> completedMilestones,
            String lastVisitedTask, String notes) {}

    public record SubmissionRequest(String repositoryUrl, Boolean privateRepository,
            String commitReference, String demoEvidence, String readmeEvidence,
            String testsSummary, String explanation, String aiUseDisclosure,
            Boolean secretCheckConfirmed) {}
}
