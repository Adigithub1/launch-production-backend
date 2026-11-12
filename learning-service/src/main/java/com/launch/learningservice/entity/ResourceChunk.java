package com.launch.learningservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * A searchable passage of a resource: a PDF page fragment, a timed transcript
 * segment, or a piece of a note. roadmap_key and node_key are copied from the
 * resource so retrieval needs no join for filtering.
 */
@Entity
@Table(name = "resource_chunks", indexes = { @Index(name = "idx_chunks_node", columnList = "node_key,roadmap_key"),
		@Index(name = "idx_chunks_resource", columnList = "resource_id") })
public class ResourceChunk {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "resource_id", nullable = false)
	private Long resourceId;

	@Column(name = "roadmap_key", nullable = false)
	private String roadmapKey;

	@Column(name = "node_key", nullable = false)
	private String nodeKey;

	@Column(name = "seq", nullable = false)
	private Integer seq;

	/** PDF page number (1-based), null for other types. */
	@Column(name = "page_number")
	private Integer pageNumber;

	/** Transcript start time in seconds, null for other types. */
	@Column(name = "start_seconds")
	private Integer startSeconds;

	@Column(name = "content", columnDefinition = "TEXT", nullable = false)
	private String content;

	public Long getId() {
		return id;
	}

	public Long getResourceId() {
		return resourceId;
	}

	public void setResourceId(Long resourceId) {
		this.resourceId = resourceId;
	}

	public String getRoadmapKey() {
		return roadmapKey;
	}

	public void setRoadmapKey(String roadmapKey) {
		this.roadmapKey = roadmapKey;
	}

	public String getNodeKey() {
		return nodeKey;
	}

	public void setNodeKey(String nodeKey) {
		this.nodeKey = nodeKey;
	}

	public Integer getSeq() {
		return seq;
	}

	public void setSeq(Integer seq) {
		this.seq = seq;
	}

	public Integer getPageNumber() {
		return pageNumber;
	}

	public void setPageNumber(Integer pageNumber) {
		this.pageNumber = pageNumber;
	}

	public Integer getStartSeconds() {
		return startSeconds;
	}

	public void setStartSeconds(Integer startSeconds) {
		this.startSeconds = startSeconds;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
