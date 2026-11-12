package com.launch.learningservice.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * One learning resource attached to a roadmap topic (node). Shared by all
 * students. roadmap_key = "*" means "available in every roadmap".
 *
 * type: VIDEO | BOOK | PDF | ARTICLE | NOTE | OVERVIEW content: transcript for
 * VIDEO, extracted text for BOOK/PDF, markdown for NOTE/OVERVIEW. The AI tutor
 * uses this column as its grounding context.
 */
@Entity
@Table(name = "topic_resources")
public class TopicResource {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "roadmap_key", nullable = false)
	private String roadmapKey;

	@Column(name = "node_key", nullable = false)
	private String nodeKey;

	@Column(nullable = false)
	private String type;

	@Column(nullable = false, length = 500)
	private String title;

	private String provider;

	@Column(length = 1000)
	private String url;

	@Column(name = "duration_minutes")
	private Integer durationMinutes;

	@Column(name = "sort_order")
	private Integer sortOrder;

	@Column(columnDefinition = "TEXT")
	private String content;

	@Column(nullable = false)
	private Boolean approved = Boolean.TRUE;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
		if (approved == null) {
			approved = Boolean.TRUE;
		}
		if (sortOrder == null) {
			sortOrder = 0;
		}
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getProvider() {
		return provider;
	}

	public void setProvider(String provider) {
		this.provider = provider;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public Integer getDurationMinutes() {
		return durationMinutes;
	}

	public void setDurationMinutes(Integer durationMinutes) {
		this.durationMinutes = durationMinutes;
	}

	public Integer getSortOrder() {
		return sortOrder;
	}

	public void setSortOrder(Integer sortOrder) {
		this.sortOrder = sortOrder;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public Boolean getApproved() {
		return approved;
	}

	public void setApproved(Boolean approved) {
		this.approved = approved;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
