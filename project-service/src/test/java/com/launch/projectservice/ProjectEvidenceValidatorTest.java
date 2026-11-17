package com.launch.projectservice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.launch.projectservice.dto.request.ProjectExperienceDtos.SubmissionRequest;
import com.launch.projectservice.service.ProjectEvidenceValidator;

class ProjectEvidenceValidatorTest {
    private final ProjectEvidenceValidator validator = new ProjectEvidenceValidator();

    @Test
    void acceptsCompleteEvidence() {
        var result = validator.validate(new SubmissionRequest(
                "https://github.com/student/project", false, "abc1234",
                "https://example.com/demo", "README documents setup and decisions",
                "12 automated tests pass", "The design separates ingestion from reporting and explains trade-offs.",
                "Used AI for brainstorming; verified every query.", true));
        assertTrue(result.stream().allMatch(c -> c.passed()));
    }

    @Test
    void requestsChangesForSelfReportedChecklistOnly() {
        var result = validator.validate(new SubmissionRequest("", false, "", "", "", "", "", "", false));
        assertFalse(result.stream().allMatch(c -> c.passed()));
    }
}
