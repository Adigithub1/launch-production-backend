package com.launch.learningservice.service;

import static com.launch.learningservice.dto.LearningDtos.*;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.launch.learningservice.entity.ResourceFile;
import com.launch.learningservice.entity.TopicResource;
import com.launch.learningservice.exception.ResourceNotFoundException;
import com.launch.learningservice.repository.ResourceChunkRepository;
import com.launch.learningservice.repository.ResourceFileRepository;
import com.launch.learningservice.repository.TopicResourceRepository;

/** Admin operations: bulk import, PDF upload, transcript attach, re-index, list, delete. */
@Service
public class TopicResourceService {

    public static final String GLOBAL = "*";
    public static final String FILE_URL = "/api/learning/resources/%d/file";

    private static final Set<String> TYPES = Set.of("VIDEO", "BOOK", "PDF", "ARTICLE", "NOTE", "OVERVIEW");
    private static final Set<String> UPLOAD_TYPES = Set.of("BOOK", "PDF");
    private static final long MAX_FILE_BYTES = 25L * 1024 * 1024;

    private final TopicResourceRepository repo;
    private final ResourceFileRepository files;
    private final ResourceChunkRepository chunks;
    private final ResourceIndexer indexer;

    public TopicResourceService(TopicResourceRepository repo, ResourceFileRepository files,
            ResourceChunkRepository chunks, ResourceIndexer indexer) {
        this.repo = repo;
        this.files = files;
        this.chunks = chunks;
        this.indexer = indexer;
    }

    // ---------------------------------------------------------------- import (JSON)

    /** Idempotent: the same roadmapKey + nodeKey + type + title is updated instead of duplicated. */
    @Transactional
    public ImportResult importAll(List<ResourceImportRequest> items) {
        int created = 0;
        int updated = 0;
        if (items == null) {
            return new ImportResult(0, 0);
        }
        for (ResourceImportRequest r : items) {
            if (upsert(r).isNew()) {
                created++;
            } else {
                updated++;
            }
        }
        return new ImportResult(created, updated);
    }

    @Transactional
    public ResourceAdminView create(ResourceImportRequest request) {
        return view(upsert(request).resource());
    }

    private record Upserted(TopicResource resource, boolean isNew) {
    }

    private Upserted upsert(ResourceImportRequest r) {
        if (r == null || blank(r.nodeKey()) || blank(r.type()) || blank(r.title())) {
            throw new IllegalArgumentException("nodeKey, type and title are required for every resource");
        }
        String roadmapKey = normalizeRoadmap(r.roadmapKey());
        String type = r.type().trim().toUpperCase();
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("Unsupported type '" + r.type() + "'. Allowed: " + TYPES);
        }
        String nodeKey = r.nodeKey().trim();
        String title = r.title().trim();

        TopicResource e = repo.findByRoadmapKeyAndNodeKeyAndTypeAndTitle(roadmapKey, nodeKey, type, title)
                .orElse(null);
        boolean isNew = e == null;
        if (isNew) {
            e = new TopicResource();
            e.setRoadmapKey(roadmapKey);
            e.setNodeKey(nodeKey);
            e.setType(type);
            e.setTitle(title);
        }
        e.setProvider(r.provider());
        if (r.url() != null) {
            e.setUrl(r.url()); // never wipe the URL of an uploaded PDF
        }
        e.setDurationMinutes(r.durationMinutes());
        e.setSortOrder(r.sortOrder() == null ? 0 : r.sortOrder());
        e.setApproved(Boolean.TRUE);

        // NOTE and OVERVIEW text is shown to students, so it is kept. For other types the text (a transcript)
        // only feeds the AI tutor, so it lives in the chunks table.
        boolean shown = type.equals("NOTE") || type.equals("OVERVIEW");
        boolean hasText = !blank(r.content());
        if (hasText) {
            e.setContent(shown ? r.content() : null);
        }
        e = repo.save(e);
        if (hasText) {
            indexer.indexText(e, r.content());
        }
        return new Upserted(e, isNew);
    }

    // ---------------------------------------------------------------- PDF upload

    @Transactional
    public ResourceAdminView uploadDocument(MultipartFile file, String roadmapKey, String nodeKey, String type,
            String title, String provider, Integer sortOrder) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("A PDF file is required");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File is too large. The limit is 25 MB.");
        }
        if (blank(nodeKey)) {
            throw new IllegalArgumentException("nodeKey is required");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the uploaded file", e);
        }
        if (!looksLikePdf(bytes)) {
            throw new IllegalArgumentException("Only PDF files are supported");
        }
        String t = blank(type) ? "PDF" : type.trim().toUpperCase();
        if (!UPLOAD_TYPES.contains(t)) {
            throw new IllegalArgumentException("type must be PDF or BOOK for uploads");
        }
        String fileName = file.getOriginalFilename() == null ? "document.pdf" : file.getOriginalFilename();
        String ttl = blank(title) ? stripExtension(fileName) : title.trim();
        String rk = normalizeRoadmap(roadmapKey);

        TopicResource e = repo.findByRoadmapKeyAndNodeKeyAndTypeAndTitle(rk, nodeKey.trim(), t, ttl)
                .orElseGet(() -> {
                    TopicResource n = new TopicResource();
                    n.setRoadmapKey(rk);
                    n.setNodeKey(nodeKey.trim());
                    n.setType(t);
                    n.setTitle(ttl);
                    return n;
                });
        e.setProvider(provider);
        e.setSortOrder(sortOrder == null ? 0 : sortOrder);
        e.setApproved(Boolean.TRUE);
        e = repo.save(e);
        e.setUrl(String.format(FILE_URL, e.getId()));
        e = repo.save(e);

        ResourceFile f = files.findById(e.getId()).orElseGet(ResourceFile::new);
        f.setResourceId(e.getId());
        f.setFileName(fileName);
        f.setContentType("application/pdf");
        f.setSizeBytes((long) bytes.length);
        f.setData(bytes);
        files.save(f);

        indexer.indexPdf(e, bytes); // throws (and rolls everything back) if the PDF has no extractable text
        return view(e);
    }

    // ---------------------------------------------------------------- transcript / reindex

    @Transactional
    public int attachTranscript(Long resourceId, String text) {
        TopicResource r = require(resourceId);
        if (blank(text)) {
            throw new IllegalArgumentException("Transcript text is empty");
        }
        return indexer.indexText(r, text);
    }

    @Transactional
    public int reindex(Long resourceId) {
        TopicResource r = require(resourceId);
        ResourceFile f = files.findById(resourceId).orElse(null);
        if (f != null) {
            return indexer.indexPdf(r, f.getData());
        }
        if (!blank(r.getContent())) {
            return indexer.indexText(r, r.getContent());
        }
        throw new IllegalArgumentException(
                "Nothing to re-index. Upload a PDF or attach a transcript/text for this resource first.");
    }

    // ---------------------------------------------------------------- read / delete

    @Transactional(readOnly = true)
    public List<ResourceAdminView> list(String roadmapKey, String nodeKey) {
        List<String> keys = blank(roadmapKey) ? List.of(GLOBAL) : List.of(normalizeRoadmap(roadmapKey), GLOBAL);
        return repo.findByNodeKeyAndRoadmapKeyInOrderBySortOrderAscIdAsc(nodeKey, keys).stream()
                .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ResourceFile approvedFile(Long resourceId) {
        TopicResource r = require(resourceId);
        if (!Boolean.TRUE.equals(r.getApproved())) {
            throw new ResourceNotFoundException("Resource not found: " + resourceId);
        }
        return files.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("No file stored for resource: " + resourceId));
    }

    @Transactional
    public void delete(Long resourceId) {
        chunks.deleteByResourceId(resourceId);
        if (files.existsById(resourceId)) {
            files.deleteById(resourceId);
        }
        if (repo.existsById(resourceId)) {
            repo.deleteById(resourceId);
        }
    }

    // ---------------------------------------------------------------- helpers

    private TopicResource require(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + id));
    }

    private ResourceAdminView view(TopicResource r) {
        return new ResourceAdminView(r.getId(), r.getRoadmapKey(), r.getNodeKey(), r.getType(), r.getTitle(),
                r.getProvider(), r.getUrl(), r.getSortOrder(), r.getApproved(), chunks.countByResourceId(r.getId()));
    }

    private static String normalizeRoadmap(String roadmapKey) {
        return blank(roadmapKey) ? GLOBAL : roadmapKey.trim().toLowerCase();
    }

    private static boolean looksLikePdf(byte[] b) {
        int limit = Math.min(b.length - 4, 1024);
        for (int i = 0; i <= limit; i++) {
            if (b[i] == '%' && b[i + 1] == 'P' && b[i + 2] == 'D' && b[i + 3] == 'F') {
                return true;
            }
        }
        return false;
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return (dot > 0 ? name.substring(0, dot) : name).trim();
    }

    private static boolean blank(String v) {
        return v == null || v.isBlank();
    }
}
