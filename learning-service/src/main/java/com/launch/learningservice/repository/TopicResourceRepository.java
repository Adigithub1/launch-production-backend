package com.launch.learningservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.launch.learningservice.entity.TopicResource;

public interface TopicResourceRepository extends JpaRepository<TopicResource, Long> {

	/** Student-facing: approved resources only. */
	List<TopicResource> findByNodeKeyAndRoadmapKeyInAndApprovedTrueOrderBySortOrderAscIdAsc(String nodeKey,
			Collection<String> roadmapKeys);

	/** Admin-facing: everything, including unapproved. */
	List<TopicResource> findByNodeKeyAndRoadmapKeyInOrderBySortOrderAscIdAsc(String nodeKey,
			Collection<String> roadmapKeys);

	Optional<TopicResource> findByRoadmapKeyAndNodeKeyAndTypeAndTitle(String roadmapKey, String nodeKey, String type,
			String title);
}
