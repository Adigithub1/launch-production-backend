package com.launch.projectservice.service;

import java.net.URI;
import java.util.List;

import org.springframework.stereotype.Component;

import com.launch.projectservice.dto.request.ProjectExperienceDtos.ReviewCriterion;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.SubmissionRequest;

@Component
public class ProjectEvidenceValidator {
    public List<ReviewCriterion> validate(SubmissionRequest request) {
        boolean repository = Boolean.TRUE.equals(request.privateRepository())
                ? text(request.commitReference(), 4)
                : validHttpUrl(request.repositoryUrl()) && text(request.commitReference(), 4);
        boolean demo = validHttpUrl(request.demoEvidence());
        boolean readme = text(request.readmeEvidence(), 20);
        boolean tests = text(request.testsSummary(), 15);
        boolean explanation = text(request.explanation(), 40);
        boolean disclosure = text(request.aiUseDisclosure(), 8);
        boolean secretCheck = Boolean.TRUE.equals(request.secretCheckConfirmed());

        return List.of(
                criterion("repository", "Repository and commit", repository,
                        "Provide a reachable repository URL and commit reference, or select the private-repository option and provide the commit."),
                criterion("demo", "Demo evidence", demo,
                        "Add a valid http(s) link to a demo, screenshot, export, or recorded result."),
                criterion("readme", "README", readme,
                        "Describe setup, usage, architecture, and limitations (at least 20 characters)."),
                criterion("tests", "Tests", tests,
                        "Name the checks you ran and their result (at least 15 characters)."),
                criterion("explanation", "Explanation", explanation,
                        "Explain the approach, one trade-off, and one limitation (at least 40 characters)."),
                criterion("ai", "AI-use disclosure", disclosure,
                        "State whether and how AI was used, including how its output was verified."),
                criterion("secrets", "Secret-removal check", secretCheck,
                        "Confirm that API keys, passwords, tokens, and personal data were removed."));
    }

    public void requireValidUrls(SubmissionRequest request) {
        if (!blank(request.repositoryUrl()) && !validHttpUrl(request.repositoryUrl())) {
            throw new IllegalArgumentException("Repository URL must start with http:// or https://");
        }
        if (!blank(request.demoEvidence()) && !validHttpUrl(request.demoEvidence())) {
            throw new IllegalArgumentException("Demo evidence must be a valid http(s) URL");
        }
    }

    private ReviewCriterion criterion(String key, String label, boolean passed, String fix) {
        return new ReviewCriterion(key, label, passed, passed ? "Passed declared evidence check." : fix);
    }

    private boolean validHttpUrl(String value) {
        if (blank(value)) return false;
        try {
            URI uri = URI.create(value.trim());
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean text(String value, int minimum) {
        return value != null && value.trim().length() >= minimum;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
