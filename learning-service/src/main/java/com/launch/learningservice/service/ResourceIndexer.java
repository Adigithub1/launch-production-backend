package com.launch.learningservice.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.learningservice.entity.ResourceChunk;
import com.launch.learningservice.entity.TopicResource;
import com.launch.learningservice.repository.ResourceChunkRepository;
import com.launch.learningservice.service.text.TextChunker;
import com.launch.learningservice.service.text.TranscriptParser;

/** Turns resource text (PDF pages, transcripts, notes) into searchable chunks. Re-indexing replaces old chunks. */
@Service
public class ResourceIndexer {

    private static final int CHUNK_CHARS = 1000;
    private static final int OVERLAP_CHARS = 150;
    private static final int TRANSCRIPT_CHARS = 900;

    private final ResourceChunkRepository chunks;
    private final PdfTextExtractor pdf;

    public ResourceIndexer(ResourceChunkRepository chunks, PdfTextExtractor pdf) {
        this.chunks = chunks;
        this.pdf = pdf;
    }

    /** Plain text, notes or a WebVTT/SRT transcript (detected automatically). Returns the number of chunks. */
    @Transactional
    public int indexText(TopicResource resource, String text) {
        List<ResourceChunk> rows = new ArrayList<>();
        int seq = 0;

        if (TranscriptParser.looksTimed(text)) {
            List<TranscriptParser.Cue> cues = TranscriptParser.parse(text);
            for (TranscriptParser.Passage p : TranscriptParser.toPassages(cues, TRANSCRIPT_CHARS)) {
                String clean = TextChunker.normalize(p.text(), false);
                if (!clean.isEmpty()) {
                    rows.add(row(resource, seq++, null, p.startSeconds(), clean));
                }
            }
        }
        if (rows.isEmpty()) {
            for (String piece : TextChunker.split(text, false, CHUNK_CHARS, OVERLAP_CHARS)) {
                rows.add(row(resource, seq++, null, null, piece));
            }
        }
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("The text is empty, so there is nothing to index");
        }
        replace(resource.getId(), rows);
        return rows.size();
    }

    /** Extracts text from the PDF page by page, keeping page numbers for citations. */
    @Transactional
    public int indexPdf(TopicResource resource, byte[] bytes) {
        List<ResourceChunk> rows = new ArrayList<>();
        int seq = 0;
        for (PdfTextExtractor.Page page : pdf.extract(bytes)) {
            for (String piece : TextChunker.split(page.text(), true, CHUNK_CHARS, OVERLAP_CHARS)) {
                rows.add(row(resource, seq++, page.number(), null, piece));
            }
        }
        if (rows.isEmpty()) {
            throw new IllegalArgumentException(
                    "No extractable text found. This looks like a scanned PDF; run OCR on it first and upload again.");
        }
        replace(resource.getId(), rows);
        return rows.size();
    }

    @Transactional
    public void clear(Long resourceId) {
        chunks.deleteByResourceId(resourceId);
    }

    private void replace(Long resourceId, List<ResourceChunk> rows) {
        chunks.deleteByResourceId(resourceId);
        chunks.saveAll(rows);
    }

    private ResourceChunk row(TopicResource r, int seq, Integer page, Integer startSeconds, String content) {
        ResourceChunk c = new ResourceChunk();
        c.setResourceId(r.getId());
        c.setRoadmapKey(r.getRoadmapKey());
        c.setNodeKey(r.getNodeKey());
        c.setSeq(seq);
        c.setPageNumber(page);
        c.setStartSeconds(startSeconds);
        c.setContent(content);
        return c;
    }
}
