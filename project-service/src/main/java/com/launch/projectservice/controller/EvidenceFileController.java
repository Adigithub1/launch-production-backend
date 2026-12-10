package com.launch.projectservice.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.launch.projectservice.service.ProjectEvidenceValidator;

/**
 * Upload and view project evidence for students without a laptop:
 * photos of handwritten work, screenshots from a phone, voice explanations and PDF reports.
 *
 * POST /api/project/students/{studentId}/evidence   (multipart field "file")
 *      -> { "url": "/api/project/evidence/{studentId}/{file}", "contentType": "...", "size": n }
 * GET  /api/project/evidence/{studentId}/{file}
 *
 * The returned url is what the client sends in photoUrls / audioUrl / demoEvidence.
 */
@RestController
@RequestMapping("/api/project")
@CrossOrigin(origins = "http://localhost:5173")
public class EvidenceFileController {

    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private static final Map<String, String> ALLOWED = Map.ofEntries(
            Map.entry("image/jpeg", "jpg"),
            Map.entry("image/png", "png"),
            Map.entry("image/webp", "webp"),
            Map.entry("image/heic", "heic"),
            Map.entry("audio/webm", "webm"),
            Map.entry("audio/ogg", "ogg"),
            Map.entry("audio/mpeg", "mp3"),
            Map.entry("audio/mp4", "m4a"),
            Map.entry("audio/wav", "wav"),
            Map.entry("audio/x-wav", "wav"),
            Map.entry("application/pdf", "pdf"));

    private static final Pattern FILE_NAME = Pattern.compile("^[a-f0-9-]{36}\\.[a-z0-9]{2,5}$");

    private final Path root;

    public EvidenceFileController(
            @Value("${launch.project.evidence-dir:data/project-evidence}") String evidenceDir) {
        this.root = Path.of(evidenceDir).toAbsolutePath().normalize();
    }

    @PostMapping("/students/{studentId}/evidence")
    public Map<String, Object> upload(@PathVariable Long studentId,
            @RequestParam("file") MultipartFile file) throws IOException {

        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException("studentId is required");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a photo, recording or PDF to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("File is larger than 10 MB");
        }

        String contentType = baseType(file.getContentType());
        String extension = ALLOWED.get(contentType);
        if (extension == null) {
            throw new IllegalArgumentException(
                    "Upload a JPG, PNG, WEBP or HEIC photo, a WEBM/OGG/MP3/M4A/WAV recording, or a PDF");
        }

        Path folder = root.resolve(String.valueOf(studentId));
        Files.createDirectories(folder);

        String name = UUID.randomUUID() + "." + extension;
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        }

        return Map.of(
                "url", ProjectEvidenceValidator.LOCAL_EVIDENCE_PREFIX + studentId + "/" + name,
                "contentType", contentType,
                "size", file.getSize());
    }

    @GetMapping("/evidence/{studentId}/{fileName}")
    public ResponseEntity<byte[]> view(@PathVariable Long studentId, @PathVariable String fileName) throws IOException {

        if (studentId == null || fileName == null || !FILE_NAME.matcher(fileName).matches()) {
            return ResponseEntity.notFound().build();
        }

        Path file = root.resolve(String.valueOf(studentId)).resolve(fileName).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }

        String extension = fileName.substring(fileName.lastIndexOf('.') + 1);
        String contentType = ALLOWED.entrySet().stream()
                .filter(entry -> entry.getValue().equals(extension))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(Files.readAllBytes(file));
    }

    private String baseType(String contentType) {
        if (contentType == null) return "";
        int separator = contentType.indexOf(';');
        return (separator >= 0 ? contentType.substring(0, separator) : contentType).trim().toLowerCase();
    }
}
