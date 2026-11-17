package com.launch.interviewservice.entity;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long studentId;

    private String roadmapKey;

    private Long projectId;

    private String projectTitle;

    @Column(columnDefinition = "TEXT")
    private String projectEvidenceSummary;

    @Column(nullable = false)
    private String targetRole;

    @Column(nullable = false)
    private String interviewType;

    @Column(nullable = false)
    private String difficulty;

    @Column(nullable = false)
    private String language;

    @Column(nullable = false)
    private String status;

    private Integer currentQuestionNumber;
    private Integer maximumQuestions;

    @Column(columnDefinition = "TEXT")
    private String currentQuestion;

    @Column(columnDefinition = "TEXT")
    private String transcript;

    @Column(columnDefinition = "TEXT")
    private String finalFeedback;

    @Column(columnDefinition = "TEXT")
    private String weaknesses;

    private Integer overallScore;
    private Instant startedAt;
    private Instant completedAt;

    public InterviewSession() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getRoadmapKey() { return roadmapKey; }
    public void setRoadmapKey(String roadmapKey) { this.roadmapKey = roadmapKey; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public String getProjectEvidenceSummary() { return projectEvidenceSummary; }
    public void setProjectEvidenceSummary(String projectEvidenceSummary) { this.projectEvidenceSummary = projectEvidenceSummary; }
    public String getTargetRole() { return targetRole; }
    public void setTargetRole(String targetRole) { this.targetRole = targetRole; }
    public String getInterviewType() { return interviewType; }
    public void setInterviewType(String interviewType) { this.interviewType = interviewType; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getCurrentQuestionNumber() { return currentQuestionNumber; }
    public void setCurrentQuestionNumber(Integer currentQuestionNumber) { this.currentQuestionNumber = currentQuestionNumber; }
    public Integer getMaximumQuestions() { return maximumQuestions; }
    public void setMaximumQuestions(Integer maximumQuestions) { this.maximumQuestions = maximumQuestions; }
    public String getCurrentQuestion() { return currentQuestion; }
    public void setCurrentQuestion(String currentQuestion) { this.currentQuestion = currentQuestion; }
    public String getTranscript() { return transcript; }
    public void setTranscript(String transcript) { this.transcript = transcript; }
    public String getFinalFeedback() { return finalFeedback; }
    public void setFinalFeedback(String finalFeedback) { this.finalFeedback = finalFeedback; }
    public Integer getOverallScore() { return overallScore; }
    public void setOverallScore(Integer overallScore) { this.overallScore = overallScore; }
    public String getWeaknesses() { return weaknesses; }
    public void setWeaknesses(String weaknesses) { this.weaknesses = weaknesses; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }

    // Compatibility with the existing CRUD DTO/mapper.
    public String getRoundType() { return interviewType; }
    public void setRoundType(String roundType) { this.interviewType = roundType; }
    public Integer getScore() { return overallScore; }
    public void setScore(Integer score) { this.overallScore = score; }
}
