package com.launch.projectservice.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "project_workspaces", uniqueConstraints = @UniqueConstraint(
        name = "uk_workspace_student_roadmap_node",
        columnNames = {"student_id", "roadmap_key", "node_key"}))
public class ProjectWorkspace {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Column(name = "student_id", nullable = false)
    private Long studentId;
    @Column(name = "roadmap_key", nullable = false)
    private String roadmapKey;
    @Column(name = "node_key", nullable = false)
    private String nodeKey;
    @Column(nullable = false)
    private String status;
    @Column(name = "setup_passed", nullable = false)
    private Boolean setupPassed;
    @Column(name = "completed_milestones", length = 2000)
    private String completedMilestones;
    @Column(name = "last_visited_task")
    private String lastVisitedTask;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @Column(name = "repository_url", length = 1000)
    private String repositoryUrl;
    @Column(name = "private_repository", nullable = false)
    private Boolean privateRepository;
    @Column(name = "commit_reference")
    private String commitReference;
    @Column(name = "demo_evidence", length = 1000)
    private String demoEvidence;
    @Column(name = "readme_evidence", length = 1000)
    private String readmeEvidence;
    @Column(name = "tests_summary", columnDefinition = "TEXT")
    private String testsSummary;
    @Column(columnDefinition = "TEXT")
    private String explanation;
    @Column(name = "ai_use_disclosure", columnDefinition = "TEXT")
    private String aiUseDisclosure;
    @Column(name = "secret_check_confirmed", nullable = false)
    private Boolean secretCheckConfirmed;
    @Column(name = "review_feedback", columnDefinition = "TEXT")
    private String reviewFeedback;
    @Column(name = "submission_mode", length = 30)
    private String submissionMode;
    @Column(name = "photo_urls", columnDefinition = "TEXT")
    private String photoUrls;
    @Column(name = "audio_url", length = 1000)
    private String audioUrl;
    @Column(name = "code_text", columnDefinition = "TEXT")
    private String codeText;
    @Column(name = "submission_version", nullable = false)
    private Integer submissionVersion;
    private Instant submittedAt;
    private Instant reviewedAt;
    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void create() {
        createdAt = updatedAt = Instant.now();
        if (status == null) status = "NOT_STARTED";
        if (setupPassed == null) setupPassed = false;
        if (privateRepository == null) privateRepository = false;
        if (secretCheckConfirmed == null) secretCheckConfirmed = false;
        if (submissionVersion == null) submissionVersion = 0;
    }
    @PreUpdate void update() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getRoadmapKey() { return roadmapKey; }
    public void setRoadmapKey(String roadmapKey) { this.roadmapKey = roadmapKey; }
    public String getNodeKey() { return nodeKey; }
    public void setNodeKey(String nodeKey) { this.nodeKey = nodeKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getSetupPassed() { return setupPassed; }
    public void setSetupPassed(Boolean setupPassed) { this.setupPassed = setupPassed; }
    public String getCompletedMilestones() { return completedMilestones; }
    public void setCompletedMilestones(String completedMilestones) { this.completedMilestones = completedMilestones; }
    public String getLastVisitedTask() { return lastVisitedTask; }
    public void setLastVisitedTask(String lastVisitedTask) { this.lastVisitedTask = lastVisitedTask; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    public Boolean getPrivateRepository() { return privateRepository; }
    public void setPrivateRepository(Boolean privateRepository) { this.privateRepository = privateRepository; }
    public String getCommitReference() { return commitReference; }
    public void setCommitReference(String commitReference) { this.commitReference = commitReference; }
    public String getDemoEvidence() { return demoEvidence; }
    public void setDemoEvidence(String demoEvidence) { this.demoEvidence = demoEvidence; }
    public String getReadmeEvidence() { return readmeEvidence; }
    public void setReadmeEvidence(String readmeEvidence) { this.readmeEvidence = readmeEvidence; }
    public String getTestsSummary() { return testsSummary; }
    public void setTestsSummary(String testsSummary) { this.testsSummary = testsSummary; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getAiUseDisclosure() { return aiUseDisclosure; }
    public void setAiUseDisclosure(String aiUseDisclosure) { this.aiUseDisclosure = aiUseDisclosure; }
    public Boolean getSecretCheckConfirmed() { return secretCheckConfirmed; }
    public void setSecretCheckConfirmed(Boolean secretCheckConfirmed) { this.secretCheckConfirmed = secretCheckConfirmed; }
    public String getReviewFeedback() { return reviewFeedback; }
    public void setReviewFeedback(String reviewFeedback) { this.reviewFeedback = reviewFeedback; }
    public Integer getSubmissionVersion() { return submissionVersion; }
    public void setSubmissionVersion(Integer submissionVersion) { this.submissionVersion = submissionVersion; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
    public String getSubmissionMode() { return submissionMode; }
    public void setSubmissionMode(String submissionMode) { this.submissionMode = submissionMode; }
    public String getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }
    public String getAudioUrl() { return audioUrl; }
    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }
    public String getCodeText() { return codeText; }
    public void setCodeText(String codeText) { this.codeText = codeText; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
