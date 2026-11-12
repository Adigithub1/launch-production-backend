package com.launch.learningservice.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.launch.learningservice.entity.ResourceChunk;

public interface ResourceChunkRepository extends JpaRepository<ResourceChunk, Long> {

	@Modifying
	@Query("delete from ResourceChunk c where c.resourceId = :resourceId")
	void deleteByResourceId(@Param("resourceId") Long resourceId);

	long countByResourceId(Long resourceId);

	@Query("select distinct c.resourceId from ResourceChunk c "
			+ "where c.nodeKey = :nodeKey and c.roadmapKey in :roadmapKeys")
	List<Long> indexedResourceIds(@Param("nodeKey") String nodeKey,
			@Param("roadmapKeys") Collection<String> roadmapKeys);

	/**
	 * Full-text search (built-in PostgreSQL, no extension needed; works on local PG
	 * 17 and Neon). tsQuery must come from TsQueryBuilder.build().
	 */
	@Query(value = """
			SELECT c.*
			FROM resource_chunks c
			JOIN topic_resources r ON r.id = c.resource_id
			WHERE c.node_key = :nodeKey
			  AND c.roadmap_key IN (:roadmapKeys)
			  AND r.approved = true
			  AND to_tsvector('english', c.content) @@ to_tsquery('english', :tsQuery)
			ORDER BY ts_rank_cd(to_tsvector('english', c.content), to_tsquery('english', :tsQuery)) DESC,
			         c.id
			LIMIT :lim
			""", nativeQuery = true)
	List<ResourceChunk> search(@Param("nodeKey") String nodeKey, @Param("roadmapKeys") Collection<String> roadmapKeys,
			@Param("tsQuery") String tsQuery, @Param("lim") int limit);

	/**
	 * Opening passages of the topic, used when the question has no keyword hits
	 * (for example "explain this topic").
	 */
	@Query(value = """
			SELECT c.*
			FROM resource_chunks c
			JOIN topic_resources r ON r.id = c.resource_id
			WHERE c.node_key = :nodeKey
			  AND c.roadmap_key IN (:roadmapKeys)
			  AND r.approved = true
			ORDER BY r.sort_order, r.id, c.seq
			LIMIT :lim
			""", nativeQuery = true)
	List<ResourceChunk> leading(@Param("nodeKey") String nodeKey, @Param("roadmapKeys") Collection<String> roadmapKeys,
			@Param("lim") int limit);
}
