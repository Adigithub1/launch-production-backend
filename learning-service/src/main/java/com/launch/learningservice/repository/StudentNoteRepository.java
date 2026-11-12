package com.launch.learningservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.launch.learningservice.entity.StudentNote;

public interface StudentNoteRepository extends JpaRepository<StudentNote, Long> {

	Optional<StudentNote> findByStudentIdAndRoadmapKeyAndNodeKey(Long studentId, String roadmapKey, String nodeKey);
}
