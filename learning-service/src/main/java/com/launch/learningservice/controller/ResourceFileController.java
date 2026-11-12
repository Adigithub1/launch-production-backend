package com.launch.learningservice.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.launch.learningservice.entity.ResourceFile;
import com.launch.learningservice.service.TopicResourceService;

/** Serves uploaded PDFs inline so the student UI can show them in a reader. */
@RestController
@RequestMapping("/api/learning/resources")
public class ResourceFileController {

	private final TopicResourceService service;

	public ResourceFileController(TopicResourceService service) {
		this.service = service;
	}

	@GetMapping("/{id}/file")
	public ResponseEntity<byte[]> file(@PathVariable Long id) {
		ResourceFile f = service.approvedFile(id);
		String name = f.getFileName() == null ? "document.pdf" : f.getFileName();
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
				.cacheControl(CacheControl.noCache().cachePrivate())
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.inline().filename(name, StandardCharsets.UTF_8).build().toString())
				.body(f.getData());
	}
}
