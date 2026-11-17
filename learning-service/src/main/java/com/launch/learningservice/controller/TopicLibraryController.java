package com.launch.learningservice.controller;

import static com.launch.learningservice.dto.TopicLibraryDtos.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.launch.learningservice.service.AuthorizedAssetService;
import com.launch.learningservice.service.TopicLibraryService;

@RestController
@RequestMapping("/api/learning")
public class TopicLibraryController {
    private final TopicLibraryService library;
    private final AuthorizedAssetService assets;

    public TopicLibraryController(TopicLibraryService library, AuthorizedAssetService assets) {
        this.library = library;
        this.assets = assets;
    }

    @GetMapping("/topics")
    public List<TopicSummary> topics(@RequestParam(defaultValue="1") Long studentId,
            @RequestParam(defaultValue="") String query, @RequestParam(defaultValue="") String subject) {
        return library.listTopics(studentId, query, subject);
    }

    @GetMapping("/topics/{slug}")
    public TopicDetail topic(@PathVariable String slug, @RequestParam(defaultValue="1") Long studentId) {
        return library.topic(slug, studentId);
    }

    @GetMapping("/paths")
    public List<LearningPath> paths() { return library.paths(); }

    @PutMapping("/students/{studentId}/topic-progress/{topicId}")
    public Progress progress(@PathVariable Long studentId, @PathVariable Long topicId, @RequestBody ProgressRequest request) {
        return library.saveProgress(studentId, topicId, request);
    }

    @PutMapping("/students/{studentId}/resource-activity/{resourceId}")
    public Map<String,Boolean> activity(@PathVariable Long studentId, @PathVariable Long resourceId, @RequestBody ActivityRequest request) {
        library.saveActivity(studentId, resourceId, request); return Map.of("saved", true);
    }

    @PutMapping("/students/{studentId}/topic-notes/{topicId}")
    public Map<String,Boolean> note(@PathVariable Long studentId, @PathVariable Long topicId, @RequestBody NoteRequest request) {
        library.saveNote(studentId, topicId, request); return Map.of("saved", true);
    }

    @PutMapping("/students/{studentId}/bookmarks")
    public Map<String,Boolean> bookmark(@PathVariable Long studentId, @RequestBody BookmarkRequest request) {
        library.bookmark(studentId, request); return Map.of("saved", request.saved());
    }

    @PostMapping("/students/{studentId}/practice-attempts")
    public Map<String,Object> attempt(@PathVariable Long studentId, @RequestBody AttemptRequest request) {
        return Map.of("attemptId", library.attempt(studentId, request), "evaluationLabel",
                request.evaluationLabel() == null ? "Self-check — no code was executed" : request.evaluationLabel());
    }

    @PostMapping("/admin/topics")
    public DraftResult createDraft(@RequestBody TopicDraftRequest request) { return library.createDraft(request); }

    @PostMapping("/admin/topic-versions/{versionId}/transition")
    public WorkflowResult transition(@PathVariable Long versionId, @RequestParam String action) {
        return library.transition(versionId, action);
    }

    @PostMapping(path="/admin/lessons/{lessonId}/resources/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> upload(@PathVariable long lessonId, @RequestParam String title,
            @RequestParam boolean rightsConfirmed, @RequestPart("file") MultipartFile file) throws IOException {
        return assets.upload(lessonId, title, rightsConfirmed, file);
    }
}
