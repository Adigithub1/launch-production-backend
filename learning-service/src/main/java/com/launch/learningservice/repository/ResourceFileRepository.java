package com.launch.learningservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.launch.learningservice.entity.ResourceFile;

public interface ResourceFileRepository extends JpaRepository<ResourceFile, Long> {
}
