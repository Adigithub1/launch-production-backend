package com.launch.projectservice.service;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.launch.projectservice.dto.request.ProjectExperienceDtos.ReviewCriterion;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.SubmissionRequest;

/**
 * Checks declared project evidence.
 *
 * LAUNCH: a laptop and a Git repository are no longer required. Each submission
 * mode has its own evidence rules:
 *   LAPTOP_REPO  repository + commit, demo, README, tests, explanation (original rules)
 *   MOBILE_CODE  code written in a phone editor + output evidence + explanation
 *   PHOTO        photo(s) of handwritten / paper work + explanation
 *   VOICE        recorded voice explanation + short written summary
 *   REPORT       written report + supporting evidence (photo, link or recording)
 * Every mode requires an AI-use disclosure.
 */
@Component
public class ProjectEvidenceValidator {

    public static final String LAPTOP_REPO = "LAPTOP_REPO";
    public static final Set<String> MODES = Set.of(LAPTOP_REPO, "MOBILE_CODE", "PHOTO", "VOICE", "REPORT");

    /** Files uploaded through EvidenceFileController are served from this path. */
    public static final String LOCAL_EVIDENCE_PREFIX = "/api/project/evidence/";

    public String mode(SubmissionRequest request) {
        String mode = request == null || blank(request.mode())
                ? LAPTOP_REPO
                : request.mode().trim().toUpperCase(Locale.ROOT);
        if (!MODES.contains(mode)) {
            throw new IllegalArgumentException(
                    "mode must be one of LAPTOP_REPO, MOBILE_CODE, PHOTO, VOICE, REPORT");
        }
        return mode;
    }

    public List<ReviewCriterion> validate(SubmissionRequest request) {
        boolean disclosure = text(request.aiUseDisclosure(), 8);
        ReviewCriterion ai = criterion("ai", "AI-use disclosure", disclosure,
                "State whether and how AI was used, including how its output was verified.");

        return switch (mode(request)) {
            case "MOBILE_CODE" -> List.of(
                    criterion("code", "Code written on your phone", text(request.codeText(), 20),
                            "Paste the code you wrote in the mobile editor (at least 20 characters)."),
                    criterion("output", "Output evidence",
                            text(request.testsSummary(), 15) || validEvidence(request.demoEvidence()) || hasPhoto(request),
                            "Paste the program output, or attach a screenshot of it running."),
                    criterion("explanation", "Explanation", text(request.explanation(), 40),
                            "Explain the approach, one trade-off, and one limitation (at least 40 characters)."),
                    ai,
                    criterion("secrets", "Secret-removal check", Boolean.TRUE.equals(request.secretCheckConfirmed()),
                            "Confirm that passwords, keys and personal data were removed."));
            case "PHOTO" -> List.of(
                    criterion("photo", "Photo of your work", hasPhoto(request),
                            "Upload at least one clear photo of your handwritten or paper work."),
                    criterion("explanation", "Explanation", text(request.explanation(), 40),
                            "Explain what you wrote and how it works (at least 40 characters)."),
                    ai);
            case "VOICE" -> List.of(
                    criterion("voice", "Voice explanation", validEvidence(request.audioUrl()),
                            "Record and upload a short voice explanation of your work."),
                    criterion("summary", "Short written summary", text(request.explanation(), 20),
                            "Add a short written summary of what you explained (at least 20 characters)."),
                    ai);
            case "REPORT" -> List.of(
                    criterion("report", "Written report", text(request.explanation(), 150),
                            "Write the report: context, what you did, findings and what you learned (at least 150 characters)."),
                    criterion("evidence", "Supporting evidence",
                            hasPhoto(request) || validEvidence(request.demoEvidence()) || validEvidence(request.audioUrl()),
                            "Attach a photo, link or recording that supports the report."),
                    ai);
            default -> laptop(request, ai);
        };
    }

    private List<ReviewCriterion> laptop(SubmissionRequest request, ReviewCriterion ai) {
        boolean repository = Boolean.TRUE.equals(request.privateRepository())
                ? text(request.commitReference(), 4)
                : validHttpUrl(request.repositoryUrl()) && text(request.commitReference(), 4);
        boolean demo = validEvidence(request.demoEvidence());
        boolean readme = text(request.readmeEvidence(), 20);
        boolean tests = text(request.testsSummary(), 15);
        boolean explanation = text(request.explanation(), 40);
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
                ai,
                criterion("secrets", "Secret-removal check", secretCheck,
                        "Confirm that API keys, passwords, tokens, and personal data were removed."));
    }

    public void requireValidUrls(SubmissionRequest request) {
        mode(request);
        if (!blank(request.repositoryUrl()) && !validHttpUrl(request.repositoryUrl())) {
            throw new IllegalArgumentException("Repository URL must start with http:// or https://");
        }
        if (!blank(request.demoEvidence()) && !validEvidence(request.demoEvidence())) {
            throw new IllegalArgumentException("Demo evidence must be a valid http(s) URL or an uploaded file");
        }
        if (!blank(request.audioUrl()) && !validEvidence(request.audioUrl())) {
            throw new IllegalArgumentException("Voice recording must be an uploaded file or a valid http(s) URL");
        }
        if (request.photoUrls() != null) {
            if (request.photoUrls().size() > 10) {
                throw new IllegalArgumentException("Upload at most 10 photos");
            }
            for (String photo : request.photoUrls()) {
                if (!validEvidence(photo)) {
                    throw new IllegalArgumentException("Each photo must be an uploaded file or a valid http(s) URL");
                }
            }
        }
    }

    private boolean hasPhoto(SubmissionRequest request) {
        return request.photoUrls() != null && request.photoUrls().stream().anyMatch(this::validEvidence);
    }

    private ReviewCriterion criterion(String key, String label, boolean passed, String fix) {
        return new ReviewCriterion(key, label, passed, passed ? "Passed declared evidence check." : fix);
    }

    private boolean validEvidence(String value) {
        if (blank(value)) return false;
        String trimmed = value.trim();
        return trimmed.startsWith(LOCAL_EVIDENCE_PREFIX) && !trimmed.contains("..") || validHttpUrl(trimmed);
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
