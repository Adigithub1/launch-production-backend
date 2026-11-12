package com.launch.interviewservice.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewSessionRequest {
	@jakarta.validation.constraints.NotNull
	private Long studentId;
	@jakarta.validation.constraints.NotNull
	private String roundType;
	@jakarta.validation.constraints.NotNull
	private String status;
	@jakarta.validation.constraints.NotNull
	private Integer score;
	@jakarta.validation.constraints.NotNull
	private String weaknesses;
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