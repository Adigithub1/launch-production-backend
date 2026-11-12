package com.launch.learningservice.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.launch.learningservice.dto.LearningDtos.ImportResult;
import com.launch.learningservice.dto.LearningDtos.ResourceAdminView;
import com.launch.learningservice.dto.LearningDtos.ResourceImportRequest;
import com.launch.learningservice.service.TopicResourceService;

/**
 * Admin endpoints to load roadmap videos, PDFs, transcripts and notes. Restrict
 * /api/learning/admin/** to admin/TPO roles in your gateway or security config.
 */
@RestController
@RequestMapping("/api/learning/admin/resources")
public class TopicResourceAdminController {

	private final TopicResourceService service;

	public TopicResourceAdminController(TopicResourceService service) {
		this.service = service;
	}

	/**
	 * Bulk JSON import: videos, links, notes, overviews (a transcript can go in
	 * "content").
	 */
	@PostMapping("/import")
	public ImportResult importAll(@RequestBody List<ResourceImportRequest> items) {
		return service.importAll(items);
	}

	/** Create or update one resource from JSON. */
	@PostMapping
	public ResourceAdminView create(@RequestBody ResourceImportRequest request) {
		return service.create(request);
	}

	/**
	 * Upload a PDF (multipart). Text is extracted page by page so the AI tutor can
	 * cite page numbers.
	 */
	@PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResourceAdminView upload(@RequestPart("file") MultipartFile file, @RequestParam String nodeKey,
			@RequestParam(required = false) String roadmapKey, @RequestParam(required = false) String type,
			@RequestParam(required = false) String title, @RequestParam(required = false) String provider,
			@RequestParam(required = false) Integer sortOrder) {
		return service.uploadDocument(file, roadmapKey, nodeKey, type, title, provider, sortOrder);
	}

	/**
	 * Attach a transcript to an existing resource: a .vtt/.srt/.txt file, or pasted
	 * text in "text".
	 */
	@PostMapping(path = "/{id}/transcript", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Map<String, Object> transcript(@PathVariable Long id,
			@RequestPart(value = "file", required = false) MultipartFile file,
			@RequestParam(value = "text", required = false) String text) throws IOException {
		String raw = text;
		if (file != null && !file.isEmpty()) {
			raw = new String(file.getBytes(), StandardCharsets.UTF_8);
		}
		return Map.of("resourceId", id, "chunks", service.attachTranscript(id, raw));
	}

	@PostMapping("/{id}/reindex")
	public Map<String, Object> reindex(@PathVariable Long id) {
		return Map.of("resourceId", id, "chunks", service.reindex(id));
	}

	@GetMapping
	public List<ResourceAdminView> list(@RequestParam(required = false) String roadmapKey,
			@RequestParam String nodeKey) {
		return service.list(roadmapKey, nodeKey);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		service.delete(id);
	}
}
