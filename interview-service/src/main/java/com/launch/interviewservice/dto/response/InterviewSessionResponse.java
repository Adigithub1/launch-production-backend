package com.launch.interviewservice.dto.response;

public class InterviewSessionResponse {

    private String id;
    private Long studentId;
    private String roundType;
    private String status;
    private Integer score;
    private String weaknesses;

    // REQUIRED by InterviewSessionMapper
    public InterviewSessionResponse() {
    }

    // Keep parameterized constructor if other code uses it
    public InterviewSessionResponse(
            String id,
            Long studentId,
            String roundType,
            String status,
            Integer score,
            String weaknesses) {

        this.id = id;
        this.studentId = studentId;
        this.roundType = roundType;
        this.status = status;
        this.score = score;
        this.weaknesses = weaknesses;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getRoundType() {
        return roundType;
    }

    public void setRoundType(String roundType) {
        this.roundType = roundType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getWeaknesses() {
        return weaknesses;
    }

    public void setWeaknesses(String weaknesses) {
        this.weaknesses = weaknesses;
    }
}