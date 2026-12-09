package com.launch.roadmapservice.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "roadmaps", uniqueConstraints = @UniqueConstraint(name = "uk_roadmap_student", columnNames = "student_id"))

@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Roadmap {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "student_id", nullable = false)
	private Long studentId;
	@Column(name = "roadmap_key", length = 160)
	private String roadmapKey;
	@Column(nullable = false)
	private Long version;
	@Column(name = "target_role", nullable = false)
	private String targetRole;
	@Column(nullable = false)
	private String label;
	@Column(name = "technology_stack", length = 30)
	private String stack;
	@Column(nullable = false)
	private String status;
	@ElementCollection
	@CollectionTable(name = "roadmap_current_skills", joinColumns = @JoinColumn(name = "roadmap_id"))
	@Column(name = "skill_name", nullable = false)
	@OrderColumn(name = "display_order")
	@Builder.Default
	private List<String> currentSkills = new ArrayList<>();
	@ElementCollection
	@CollectionTable(name = "roadmap_missing_skills", joinColumns = @JoinColumn(name = "roadmap_id"))
	@Column(name = "skill_name", nullable = false)
	@OrderColumn(name = "display_order")
	@Builder.Default
	private List<String> missingSkills = new ArrayList<>();
	@ElementCollection
	@CollectionTable(name = "roadmap_projects", joinColumns = @JoinColumn(name = "roadmap_id"))
	@Column(name = "project_name", nullable = false)
	@OrderColumn(name = "display_order")
	@Builder.Default
	private List<String> projects = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getStudentId() {
		return studentId;
	}

	public void setStudentId(Long studentId) {
		this.studentId = studentId;
	}

	public String getRoadmapKey() {
		return roadmapKey;
	}

	public void setRoadmapKey(String roadmapKey) {
		this.roadmapKey = roadmapKey;
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(Long version) {
		this.version = version;
	}

	public String getTargetRole() {
		return targetRole;
	}

	public void setTargetRole(String targetRole) {
		this.targetRole = targetRole;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
	

	public String getStack() {
		return stack;
	}

	public void setStack(String stack) {
		this.stack = stack;
	}

	public List<String> getCurrentSkills() {
		return currentSkills;
	}

	public void setCurrentSkills(List<String> currentSkills) {
		this.currentSkills = currentSkills == null ? new ArrayList<>() : new ArrayList<>(currentSkills);
	}

	public List<String> getMissingSkills() {
		return missingSkills;
	}

	public void setMissingSkills(List<String> missingSkills) {
		this.missingSkills = missingSkills == null ? new ArrayList<>() : new ArrayList<>(missingSkills);
	}

	public List<String> getProjects() {
		return projects;
	}

	public void setProjects(List<String> projects) {
		this.projects = projects == null ? new ArrayList<>() : new ArrayList<>(projects);
	}

	@Override
	public String toString() {
		return "Roadmap [id=" + id + ", studentId=" + studentId + ", roadmapKey=" + roadmapKey + ", version="
				+ version + ", targetRole=" + targetRole + ", label=" + label + ", stack=" + stack + ", status="
				+ status + "]";
	}

	

}
