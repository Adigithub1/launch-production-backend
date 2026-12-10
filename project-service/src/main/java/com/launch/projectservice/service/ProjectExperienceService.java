package com.launch.projectservice.service;

import com.launch.projectservice.game.GameEvents;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.projectservice.dto.request.ProjectExperienceDtos.Milestone;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.Overview;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.ReviewCriterion;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.Submission;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.SubmissionRequest;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.WorkspaceResponse;
import com.launch.projectservice.dto.request.ProjectExperienceDtos.WorkspaceUpdate;
import com.launch.projectservice.entity.Project;
import com.launch.projectservice.entity.ProjectWorkspace;
import com.launch.projectservice.repository.ProjectRepository;
import com.launch.projectservice.repository.ProjectWorkspaceRepository;

@Service
public class ProjectExperienceService {
    private static final List<String> MILESTONE_KEYS = List.of("setup", "first-result", "core-build", "quality", "explain");

    private final ProjectRepository projects;
    private final ProjectWorkspaceRepository workspaces;
    private final ProjectEvidenceValidator validator;

    public ProjectExperienceService(ProjectRepository projects, ProjectWorkspaceRepository workspaces,
            ProjectEvidenceValidator validator) {
        this.projects = projects;
        this.workspaces = workspaces;
        this.validator = validator;
    }

    @Transactional
    public WorkspaceResponse get(Long studentId, String roadmapKey, String nodeKey) {
        Project project = requireProject(studentId, roadmapKey, nodeKey);
        return response(project, workspace(project));
    }

    @Transactional
    public WorkspaceResponse start(Long studentId, String roadmapKey, String nodeKey) {
        Project project = requireProject(studentId, roadmapKey, nodeKey);
        ProjectSyncService.requireUnlocked(project);
        ProjectWorkspace workspace = workspace(project);
        if ("NOT_STARTED".equals(workspace.getStatus())) workspace.setStatus("BUILDING");
        if ("NOT_STARTED".equals(project.getStatus())) project.setStatus("BUILDING");
        projects.save(project);
        return response(project, workspaces.save(workspace));
    }

    @Transactional
    public WorkspaceResponse update(Long studentId, String roadmapKey, String nodeKey, WorkspaceUpdate request) {
        Project project = requireProject(studentId, roadmapKey, nodeKey);
        ProjectSyncService.requireUnlocked(project);
        ProjectWorkspace workspace = workspace(project);
        Set<String> completed = new LinkedHashSet<>();
        Set<String> milestonesBefore = new LinkedHashSet<>(completed(workspace));
        if (request.completedMilestones() != null) {
            request.completedMilestones().stream().filter(MILESTONE_KEYS::contains).forEach(completed::add);
            workspace.setCompletedMilestones(String.join(",", completed));
        } else {
            completed.addAll(completed(workspace));
        }
        if (request.setupPassed() != null) workspace.setSetupPassed(request.setupPassed());
        if (request.lastVisitedTask() != null) workspace.setLastVisitedTask(clean(request.lastVisitedTask(), 200));
        if (request.notes() != null) workspace.setNotes(clean(request.notes(), 12000));
        if ("NOT_STARTED".equals(workspace.getStatus())) workspace.setStatus("BUILDING");

        int progress = Math.min(90, completed.size() * 18);
        for (String milestone : completed) {
            if (!milestonesBefore.contains(milestone)) {
                GameEvents.send("PROJECT_MILESTONE", studentId, roadmapKey + ":" + nodeKey + ":" + milestone, null);
            }
        }
        project.setProgress(progress);
        project.setStatus("BUILDING");
        projects.save(project);
        return response(project, workspaces.save(workspace));
    }

    @Transactional
    public WorkspaceResponse submit(Long studentId, String roadmapKey, String nodeKey, SubmissionRequest request) {
        if (request == null) throw new IllegalArgumentException("Submission evidence is required");
        validator.requireValidUrls(request);
        Project project = requireProject(studentId, roadmapKey, nodeKey);
        ProjectSyncService.requireUnlocked(project);
        ProjectWorkspace workspace = workspace(project);

        workspace.setRepositoryUrl(clean(request.repositoryUrl(), 1000));
        workspace.setPrivateRepository(Boolean.TRUE.equals(request.privateRepository()));
        workspace.setCommitReference(clean(request.commitReference(), 200));
        workspace.setDemoEvidence(clean(request.demoEvidence(), 1000));
        workspace.setReadmeEvidence(clean(request.readmeEvidence(), 1000));
        workspace.setTestsSummary(clean(request.testsSummary(), 12000));
        workspace.setExplanation(clean(request.explanation(), 12000));
        workspace.setAiUseDisclosure(clean(request.aiUseDisclosure(), 12000));
        workspace.setSecretCheckConfirmed(Boolean.TRUE.equals(request.secretCheckConfirmed()));
        workspace.setSubmissionMode(validator.mode(request));
        workspace.setPhotoUrls(request.photoUrls() == null ? null
                : clean(String.join("\n", request.photoUrls().stream()
                        .filter(url -> url != null && !url.isBlank()).map(String::trim).toList()), 12000));
        workspace.setAudioUrl(clean(request.audioUrl(), 1000));
        workspace.setCodeText(clean(request.codeText(), 20000));
        workspace.setSubmissionVersion((workspace.getSubmissionVersion() == null ? 0 : workspace.getSubmissionVersion()) + 1);
        workspace.setSubmittedAt(Instant.now());
        workspace.setStatus("SUBMITTED");
        project.setStatus("SUBMITTED");
        project.setProgress(Math.max(90, value(project.getProgress())));

        List<ReviewCriterion> criteria = validator.validate(request);
        boolean passed = criteria.stream().allMatch(ReviewCriterion::passed);
        workspace.setReviewedAt(Instant.now());
        workspace.setReviewFeedback(feedback(criteria));
        workspace.setStatus(passed ? "COMPLETE" : "CHANGES_REQUESTED");
        project.setStatus(passed ? "COMPLETED" : "CHANGES_REQUESTED");
        project.setProgress(passed ? 100 : 90);

        projects.save(project);
        workspaces.save(workspace);
        if (passed) {
            GameEvents.send("PROJECT_VERIFIED", studentId, roadmapKey.trim().toLowerCase() + ":" + nodeKey, null);
        }
        return response(project, workspace);
    }

    private Project requireProject(Long studentId, String roadmapKey, String nodeKey) {
        if (studentId == null) throw new IllegalArgumentException("studentId is required");
        if (blank(roadmapKey) || blank(nodeKey)) throw new IllegalArgumentException("roadmapKey and nodeKey are required");
        return projects.findByStudentIdAndRoadmapKeyAndNodeKey(studentId, roadmapKey.trim().toLowerCase(), nodeKey)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + nodeKey));
    }

    private ProjectWorkspace workspace(Project project) {
        return workspaces.findByStudentIdAndRoadmapKeyAndNodeKey(
                project.getStudentId(), project.getRoadmapKey(), project.getNodeKey()).orElseGet(() -> {
                    ProjectWorkspace w = new ProjectWorkspace();
                    w.setProjectId(project.getId());
                    w.setStudentId(project.getStudentId());
                    w.setRoadmapKey(project.getRoadmapKey());
                    w.setNodeKey(project.getNodeKey());
                    w.setStatus("NOT_STARTED");
                    w.setSetupPassed(false);
                    w.setPrivateRepository(false);
                    w.setSecretCheckConfirmed(false);
                    w.setSubmissionVersion(0);
                    return workspaces.save(w);
                });
    }

    private WorkspaceResponse response(Project project, ProjectWorkspace workspace) {
        Set<String> completed = completed(workspace);
        List<Milestone> milestones = milestones(project, completed);
        List<String> photos = photoList(workspace.getPhotoUrls());
        SubmissionRequest evidence = new SubmissionRequest(workspace.getRepositoryUrl(), workspace.getPrivateRepository(),
                workspace.getCommitReference(), workspace.getDemoEvidence(), workspace.getReadmeEvidence(),
                workspace.getTestsSummary(), workspace.getExplanation(), workspace.getAiUseDisclosure(),
                workspace.getSecretCheckConfirmed(), workspace.getSubmissionMode(), photos,
                workspace.getAudioUrl(), workspace.getCodeText());
        List<ReviewCriterion> criteria = workspace.getSubmissionVersion() != null && workspace.getSubmissionVersion() > 0
                ? validator.validate(evidence) : List.of();
        Submission submission = new Submission(workspace.getRepositoryUrl(), Boolean.TRUE.equals(workspace.getPrivateRepository()),
                workspace.getCommitReference(), workspace.getDemoEvidence(), workspace.getReadmeEvidence(),
                workspace.getTestsSummary(), workspace.getExplanation(), workspace.getAiUseDisclosure(),
                Boolean.TRUE.equals(workspace.getSecretCheckConfirmed()), workspace.getSubmissionVersion(),
                workspace.getSubmittedAt(), workspace.getReviewedAt(), criteria,
                workspace.getSubmissionMode() == null ? ProjectEvidenceValidator.LAPTOP_REPO : workspace.getSubmissionMode(),
                photos, workspace.getAudioUrl(), workspace.getCodeText());
        return new WorkspaceResponse(project.getId(), project.getStudentId(), project.getRoadmapKey(), project.getNodeKey(),
                project.getTitle(), project.getTargetRole(), project.getLevel(), workspace.getStatus(),
                value(project.getProgress()), Boolean.TRUE.equals(workspace.getSetupPassed()), workspace.getNotes(),
                workspace.getLastVisitedTask(), overview(project), milestones, submission, workspace.getReviewFeedback());
    }

    private List<String> photoList(String stored) {
        if (stored == null || stored.isBlank()) return List.of();
        return java.util.Arrays.stream(stored.split("\n")).map(String::trim).filter(value -> !value.isEmpty()).toList();
    }

    private Overview overview(Project project) {
        String title = project.getTitle() == null ? "applied project" : project.getTitle();
        return new Overview(
                "Build a working " + title + " that demonstrates a real problem, a reproducible result, and decisions you can explain.",
                "Hiring teams and reviewers evaluating readiness for " + value(project.getTargetRole(), "the selected role"),
                value(project.getStream(), "Use the tools named in your roadmap and document exact versions."),
                List.of("Complete the linked roadmap topics in Learning", "Choose how you will submit: laptop, phone, photo, voice or report"),
                List.of("Laptop or shared/lab computer: submit a repository",
                        "Phone only: write and run code in the mobile editor, or upload screenshots",
                        "No device: upload a photo of handwritten work, a voice explanation, or a written report"),
                "6-10 focused hours", List.of("Working source", "README with setup and decisions", "Tests or reproducible checks",
                        "Demo evidence", "Short explanation and AI-use disclosure"),
                "Before sharing, remove secrets and personal data. You may use a private repository; only declared evidence is stored.");
    }

    private List<Milestone> milestones(Project project, Set<String> completed) {
        return List.of(
                milestone("setup", "Setup check", "Run the toolchain and capture the expected version/output.", "20-30 minutes",
                        List.of("Exact versions recorded", "Starter command succeeds", "No secrets are committed"),
                        "Environment setup", List.of("Check PATH and versions", "Compare the exact error with the expected command", "Restart the terminal after environment changes"),
                        "Produce the first working output.", completed),
                milestone("first-result", "First working result", "Create one small, visible result before expanding scope.", "25 minutes",
                        List.of("Result is reproducible", "Input and output are preserved", "The result is explained"),
                        "Core concepts", List.of("Reduce the input to one example", "Verify one assumption at a time", "Save the command and output"),
                        "Build the complete core flow.", completed),
                milestone("core-build", "Core build", "Implement the main flow for " + project.getTitle() + ".", "2-4 sessions",
                        List.of("Happy path works", "Errors are handled", "Data flow is documented"),
                        "Applied roadmap topics", List.of("Split the flow into input, processing, and output", "Commit after each working slice", "Use logs without sensitive data"),
                        "Add quality checks and tests.", completed),
                milestone("quality", "Quality and evidence", "Test the result and prepare evidence a reviewer can verify.", "45-60 minutes",
                        List.of("Tests/checks named", "README setup works", "Demo evidence is accessible"),
                        "Testing and documentation", List.of("Test one normal and one failure case", "Have a new terminal follow the README", "Capture evidence after the final commit"),
                        "Explain one decision and limitation.", completed),
                milestone("explain", "Explain and modify", "Explain the architecture, trade-off, bug, and one small change.", "30 minutes",
                        List.of("Architecture explained", "Trade-off and limitation stated", "Small change described or implemented"),
                        "Interview preparation", List.of("Use problem → choice → result", "Name what you would improve next", "Tie every claim to evidence"),
                        "Submit the evidence for declared-rule review.", completed));
    }

    private Milestone milestone(String key, String title, String outcome, String time, List<String> criteria,
            String lesson, List<String> hints, String next, Set<String> completed) {
        return new Milestone(key, title, outcome, time, criteria, lesson, hints, next, completed.contains(key));
    }

    private Set<String> completed(ProjectWorkspace workspace) {
        if (blank(workspace.getCompletedMilestones())) return new LinkedHashSet<>();
        return Arrays.stream(workspace.getCompletedMilestones().split(",")).map(String::trim)
                .filter(MILESTONE_KEYS::contains).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String feedback(List<ReviewCriterion> criteria) {
        long passed = criteria.stream().filter(ReviewCriterion::passed).count();
        String fixes = criteria.stream().filter(c -> !c.passed()).map(c -> c.label() + ": " + c.feedback())
                .collect(Collectors.joining("\n"));
        return passed == criteria.size()
                ? "Declared evidence review passed " + passed + "/" + criteria.size() + " checks. Completion records these checks; it is not an authorship claim."
                : "Changes requested: " + passed + "/" + criteria.size() + " checks passed.\n" + fixes;
    }

    private int value(Integer value) { return value == null ? 0 : value; }
    private String value(String value, String fallback) { return blank(value) ? fallback : value; }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String clean(String value, int maximum) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.length() <= maximum ? trimmed : trimmed.substring(0, maximum);
    }
}
