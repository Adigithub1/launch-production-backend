package com.launch.roadmapservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "student_roadmap_preferences", uniqueConstraints = {
        @UniqueConstraint(name = "uk_student_roadmap_preference", columnNames = "student_id") })
public class StudentRoadmapPreference {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "roadmap_view", nullable = false, length = 16)
    private String roadmapView = "overview";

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

    public String getRoadmapView() {
        return roadmapView;
    }

    public void setRoadmapView(String roadmapView) {
        this.roadmapView = roadmapView;
    }
}
