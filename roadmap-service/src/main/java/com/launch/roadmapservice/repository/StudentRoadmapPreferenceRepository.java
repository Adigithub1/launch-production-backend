package com.launch.roadmapservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.launch.roadmapservice.entity.StudentRoadmapPreference;

public interface StudentRoadmapPreferenceRepository extends JpaRepository<StudentRoadmapPreference, Long> {
    Optional<StudentRoadmapPreference> findByStudentId(Long studentId);
}
