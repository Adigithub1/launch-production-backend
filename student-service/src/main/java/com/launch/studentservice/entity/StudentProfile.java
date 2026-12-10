package com.launch.studentservice.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "student_profiles")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private Long userId;

	private String name;

	@Column(unique = true)
	private String email;

	private String phone;

	private String stream;

	private String branch;

	private String specialization;

	private String targetRole;

	@Column(name = "technology_stack", length = 50)
	private String stack;

	private String designation;

	private String college;

	private String graduationYear;

	@Column(length = 2000)
	private String skills;

	@Column(length = 2000)
	private String interests;

	private String resumeKey;

	@Column(name = "device_access", length = 30)
	private String deviceAccess;

	private Instant createdAt;

	private Instant updatedAt;

	@PrePersist
	void create() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getStream() {
		return stream;
	}

	public void setStream(String stream) {
		this.stream = stream;
	}

	public String getBranch() {
		return branch;
	}

	public void setBranch(String branch) {
		this.branch = branch;
	}

	public String getSpecialization() {
		return specialization;
	}

	public void setSpecialization(String specialization) {
		this.specialization = specialization;
	}

	public String getTargetRole() {
		return targetRole;
	}

	public void setTargetRole(String targetRole) {
		this.targetRole = targetRole;
	}

	public String getDesignation() {
		return designation;
	}

	public void setDesignation(String designation) {
		this.designation = designation;
	}

	public String getCollege() {
		return college;
	}

	public void setCollege(String college) {
		this.college = college;
	}

	public String getGraduationYear() {
		return graduationYear;
	}

	public void setGraduationYear(String graduationYear) {
		this.graduationYear = graduationYear;
	}

	public String getSkills() {
		return skills;
	}

	public void setSkills(String skills) {
		this.skills = skills;
	}

	public String getInterests() {
		return interests;
	}

	public void setInterests(String interests) {
		this.interests = interests;
	}

	/** LAPTOP, MOBILE_ONLY, SHARED_COMPUTER or OFFLINE. Used to suggest how projects are submitted. */
	public String getDeviceAccess() {
		return deviceAccess;
	}

	public void setDeviceAccess(String deviceAccess) {
		this.deviceAccess = deviceAccess;
	}

	public String getResumeKey() {
		return resumeKey;
	}

	public void setResumeKey(String resumeKey) {
		this.resumeKey = resumeKey;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getStack() {
		return stack;
	}

	public void setStack(String stack) {
		this.stack = stack;
	}

	@Override
	public String toString() {
		return "StudentProfile [id=" + id + ", userId=" + userId + ", name=" + name + ", email=" + email + ", phone="
				+ phone + ", stream=" + stream + ", branch=" + branch + ", specialization=" + specialization
				+ ", targetRole=" + targetRole + ", stack=" + stack + ", designation=" + designation + ", college="
				+ college + ", graduationYear=" + graduationYear + ", skills=" + skills + ", interests=" + interests
				+ ", resumeKey=" + resumeKey + ", createdAt=" + createdAt + ", updatedAt=" + updatedAt + "]";
	}

}