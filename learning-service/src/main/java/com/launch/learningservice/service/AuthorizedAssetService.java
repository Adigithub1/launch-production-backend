package com.launch.learningservice.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthorizedAssetService {
    private static final long MAX_BYTES = 25L * 1024L * 1024L;
    private static final Set<String> ALLOWED = Set.of("application/pdf", "video/mp4", "video/webm");
    private final JdbcTemplate jdbc;
    private final Path storage;

    public AuthorizedAssetService(JdbcTemplate jdbc,
            @Value("${launch.learning.asset-directory:${java.io.tmpdir}/launch-learning-assets}") String directory) throws IOException {
        this.jdbc = jdbc;
        this.storage = Path.of(directory).toAbsolutePath().normalize();
        Files.createDirectories(storage);
    }

    @Transactional
    public Map<String,Object> upload(long lessonId, String title, boolean rightsConfirmed, MultipartFile file) throws IOException {
        if (!rightsConfirmed) throw new IllegalArgumentException("Publishing rights must be confirmed");
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("File is required");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("File exceeds the 25 MB pilot limit");
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!ALLOWED.contains(type)) throw new IllegalArgumentException("Only PDF, MP4 and WebM are accepted");
        String original = Path.of(file.getOriginalFilename() == null ? "asset" : file.getOriginalFilename()).getFileName().toString();
        String key = UUID.randomUUID() + "-" + original.replaceAll("[^A-Za-z0-9._-]", "_");
        Path target = storage.resolve(key).normalize();
        if (!target.startsWith(storage)) throw new IllegalArgumentException("Unsafe file name");
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        String resourceType = type.equals("application/pdf") ? "PDF" : "VIDEO";
        String availability = resourceType.equals("VIDEO") ? "PROCESSING" : "AVAILABLE";
        Long id = jdbc.queryForObject("""
            INSERT INTO resources(lesson_id,resource_type,title,hosted_asset_key,permission_type,rights_note,availability,playback_tracking,last_checked_at)
            VALUES(?,?,?,?,'AUTHORISED_UPLOAD','Rights confirmed by uploading administrator',?,CASE WHEN ?='VIDEO' THEN 'POSITION_SUPPORTED' ELSE 'NONE' END,now()) RETURNING id
            """, Long.class, lessonId, resourceType, title, key, availability, resourceType);
        return Map.of("resourceId", id, "assetKey", key, "availability", availability,
                "notice", resourceType.equals("VIDEO") ? "Uploading complete; processing and malware scan are still required before Ready." : "Upload stored; production malware scanning must complete before publication.");
    }
}
