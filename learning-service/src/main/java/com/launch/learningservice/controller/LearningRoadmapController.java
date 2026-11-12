package com.launch.learningservice.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.launch.learningservice.dto.LearningDtos.AiRequest;
import com.launch.learningservice.dto.LearningDtos.AiResponse;
import com.launch.learningservice.dto.LearningDtos.AiStreamRequest;
import com.launch.learningservice.dto.LearningDtos.LearningPathResponse;
import com.launch.learningservice.dto.LearningDtos.NoteRequest;
import com.launch.learningservice.dto.LearningDtos.NoteResponse;
import com.launch.learningservice.dto.LearningDtos.ProgressRequest;
import com.launch.learningservice.dto.LearningDtos.TopicResponse;
import com.launch.learningservice.service.LearningSyncService;
import com.launch.learningservice.service.TopicContentService;
import com.launch.learningservice.service.TopicQaService;

/**
 * Replaces the existing LearningRoadmapController. Existing endpoints are
 * unchanged. New: notes save, AI notes, PDF notes export, streaming AI tutor.
 */
@RestController
@RequestMapping("/api/learning/students/{studentId}")
public class LearningRoadmapController {

	private final LearningSyncService sync;
	private final TopicContentService topics;
	private final TopicQaService qa;

	public LearningRoadmapController(LearningSyncService sync, TopicContentService topics, TopicQaService qa) {
		this.sync = sync;
		this.topics = topics;
		this.qa = qa;
	}

	@PostMapping("/sync-roadmap")
	public LearningPathResponse syncRoadmap(@PathVariable Long studentId, @RequestParam String roadmapKey) {
		return sync.sync(studentId, roadmapKey);
	}

	@GetMapping("/courses")
	public LearningPathResponse courses(@PathVariable Long studentId, @RequestParam String roadmapKey) {
		return sync.get(studentId, roadmapKey);
	}

	@PutMapping("/courses/{nodeKey}/progress")
	public LearningPathResponse progress(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestBody ProgressRequest request) {
		return sync.progress(studentId, roadmapKey, nodeKey, request);
	}

	@GetMapping("/topics/{nodeKey}")
	public TopicResponse topic(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestParam String title) {
		return topics.topic(studentId, roadmapKey, nodeKey, title);
	}

	/** One-shot answer with sources. */
	@PostMapping("/topics/{nodeKey}/ai")
	public AiResponse ai(@PathVariable Long studentId, @PathVariable String nodeKey, @RequestParam String roadmapKey,
			@RequestBody AiRequest request) {
		return qa.ask(studentId, roadmapKey, nodeKey, request);
	}

	/** Live answer streamed as Server-Sent Events: sources, token, done, error. */
	@PostMapping(path = "/topics/{nodeKey}/ai/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public ResponseEntity<SseEmitter> aiStream(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestBody AiStreamRequest request) {
		SseEmitter emitter = qa.stream(studentId, roadmapKey, nodeKey, request);
		return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-cache").header("X-Accel-Buffering", "no")
				.body(emitter);
	}

	@PutMapping("/topics/{nodeKey}/notes")
	public NoteResponse saveNotes(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestBody NoteRequest request) {
		return topics.saveNote(studentId, roadmapKey, nodeKey, request);
	}

	@PostMapping("/topics/{nodeKey}/ai-notes")
	public NoteResponse aiNotes(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestParam(defaultValue = "this topic") String title) {
		return topics.generateNotes(studentId, roadmapKey, nodeKey, title);
	}

	@GetMapping("/topics/{nodeKey}/notes.pdf")
	public ResponseEntity<byte[]> notesPdf(@PathVariable Long studentId, @PathVariable String nodeKey,
			@RequestParam String roadmapKey, @RequestParam(defaultValue = "notes") String title) {
		byte[] bytes = topics.exportNotesPdf(studentId, roadmapKey, nodeKey, title);
		String fileName = title.replaceAll("[^A-Za-z0-9._-]+", "_") + "-notes.pdf";
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build().toString())
				.body(bytes);
	}
}
