package com.launch.projectservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.launch.projectservice.entity.ProjectWorkspace;

public interface ProjectWorkspaceRepository extends JpaRepository<ProjectWorkspace, Long> {
    Optional<ProjectWorkspace> findByStudentIdAndRoadmapKeyAndNodeKey(
            Long studentId, String roadmapKey, String nodeKey);
}
