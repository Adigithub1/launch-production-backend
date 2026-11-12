package com.launch.learningservice.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.learningservice.entity.ResourceChunk;
import com.launch.learningservice.entity.TopicResource;
import com.launch.learningservice.repository.ResourceChunkRepository;
import com.launch.learningservice.repository.TopicResourceRepository;
import com.launch.learningservice.service.text.TsQueryBuilder;

/** Finds the passages of a topic (videos, PDFs, notes) that best match a question. */
@Service
public class PassageRetriever {

    public record Passage(int index, Long resourceId, String type, String title, String url, Integer page,
            Integer startSeconds, String text) {
    }

    private final ResourceChunkRepository chunks;
    private final TopicResourceRepository resources;

    public PassageRetriever(ResourceChunkRepository chunks, TopicResourceRepository resources) {
        this.chunks = chunks;
        this.resources = resources;
    }

    @Transactional(readOnly = true)
    public List<Passage> retrieve(String roadmapKey, String nodeKey, String question, int limit) {
        List<String> keys = List.of(roadmapKey.trim().toLowerCase(), TopicResourceService.GLOBAL);
        String tsQuery = TsQueryBuilder.build(question);

        Map<Long, ResourceChunk> picked = new LinkedHashMap<>();
        if (!tsQuery.isBlank()) {
            for (ResourceChunk c : chunks.search(nodeKey, keys, tsQuery, limit)) {
                picked.put(c.getId(), c);
            }
        }
        // Too few keyword hits: add the opening passages so general questions still get context.
        if (picked.size() < Math.min(3, limit)) {
            for (ResourceChunk c : chunks.leading(nodeKey, keys, limit)) {
                if (picked.size() >= limit) {
                    break;
                }
                picked.putIfAbsent(c.getId(), c);
            }
        }
        if (picked.isEmpty()) {
            return List.of();
        }

        Map<Long, TopicResource> byId = resources
                .findAllById(picked.values().stream().map(ResourceChunk::getResourceId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(TopicResource::getId, r -> r));

        List<Passage> out = new ArrayList<>();
        int index = 1;
        for (ResourceChunk c : picked.values()) {
            TopicResource r = byId.get(c.getResourceId());
            if (r == null) {
                continue;
            }
            out.add(new Passage(index++, r.getId(), r.getType(), r.getTitle(), r.getUrl(), c.getPageNumber(),
                    c.getStartSeconds(), c.getContent()));
        }
        return out;
    }
}
